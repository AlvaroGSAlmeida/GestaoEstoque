package com.gestaoestoque

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.gestaoestoque.adapter.ProductAdapter
import com.gestaoestoque.data.AppDatabase
import com.gestaoestoque.data.Product
import com.gestaoestoque.databinding.ActivitySearchBinding
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var adapter: ProductAdapter
    private val db by lazy { AppDatabase.getDatabase(this) }
    private var currentObserver: androidx.lifecycle.Observer<List<Product>>? = null
    private var currentLiveData: androidx.lifecycle.LiveData<List<Product>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)

        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSearch()
        loadAll()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Buscar Produtos"
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        adapter = ProductAdapter(
            onItemClick = { product -> showProductDetail(product) },
            onItemLongClick = { product -> showDeleteDialog(product) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun showProductDetail(product: Product) {
        val today = LocalDate.now()
        val expiry = try { LocalDate.parse(product.expiryDate) } catch (e: Exception) { today }
        val days = ChronoUnit.DAYS.between(today, expiry)

        val statusText = when {
            days < 0  -> "⛔ VENCIDO há ${-days} dia(s)"
            days == 0L -> "⚠️ VENCE HOJE!"
            days <= 7  -> "🔴 Vence em $days dia(s) - CRÍTICO"
            days <= 30 -> "🟡 Vence em $days dia(s) - ATENÇÃO"
            else       -> "🟢 Vence em $days dia(s) - OK"
        }

        AlertDialog.Builder(this)
            .setTitle("${product.name} (${product.brand})")
            .setMessage(
                """
                📦 Categoria: ${product.category}
                🔢 Quantidade: ${product.quantity} ${product.unit}
                📅 Validade: ${product.expiryDate}
                🏷️ Lote: ${product.batchNumber.ifEmpty { "N/A" }}
                📝 Notas: ${product.notes.ifEmpty { "—" }}
                
                $statusText
                """.trimIndent()
            )
            .setPositiveButton("Fechar", null)
            .setNeutralButton("Editar") { _, _ ->
                val intent = Intent(this, AddProductActivity::class.java).apply {
                    putExtra("product_id", product.id)
                    putExtra("product_name", product.name)
                    putExtra("product_brand", product.brand)
                    putExtra("product_category", product.category)
                    putExtra("product_quantity", product.quantity)
                    putExtra("product_unit", product.unit)
                    putExtra("product_expiry", product.expiryDate)
                    putExtra("product_batch", product.batchNumber)
                    putExtra("product_notes", product.notes)
                }
                startActivity(intent)
            }
            .setNegativeButton("Excluir") { _, _ -> showDeleteDialog(product) }
            .show()
    }

    private fun showDeleteDialog(product: Product) {
        AlertDialog.Builder(this)
            .setTitle("Excluir Produto")
            .setMessage("Deseja excluir '${product.name} (${product.brand})'?")
            .setPositiveButton("Excluir") { _, _ ->
                lifecycleScope.launch { db.productDao().deleteProduct(product) }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim()
                if (query.isEmpty()) loadAll() else search(query)
            }
        })
    }

    private fun loadAll() {
        currentLiveData?.let { it.removeObserver(currentObserver!!) }
        val obs = androidx.lifecycle.Observer<List<Product>> { products ->
            adapter.submitList(products)
            binding.tvEmpty.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
        }
        currentObserver = obs
        currentLiveData = db.productDao().getAllProducts().also { it.observe(this, obs) }
    }

    private fun search(query: String) {
        currentLiveData?.let { it.removeObserver(currentObserver!!) }
        val obs = androidx.lifecycle.Observer<List<Product>> { products ->
            adapter.submitList(products)
            binding.tvEmpty.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
        }
        currentObserver = obs
        currentLiveData = db.productDao().searchProducts("%$query%").also { it.observe(this, obs) }
    }
}
