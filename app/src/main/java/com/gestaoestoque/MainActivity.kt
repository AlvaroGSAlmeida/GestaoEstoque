package com.gestaoestoque

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.gestaoestoque.adapter.ProductAdapter
import com.gestaoestoque.data.AppDatabase
import com.gestaoestoque.data.Product
import com.gestaoestoque.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var adapter: ProductAdapter
    private val db by lazy { AppDatabase.getDatabase(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        applyTheme()
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        observeData()
        setupBottomNav()
        updateThemeIcon()
    }

    private fun applyTheme() {
        val isDark = prefs.getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun setupRecyclerView() {
        adapter = ProductAdapter(
            onItemClick = { product -> showProductDetail(product) },
            onItemLongClick = { product -> showDeleteDialog(product) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun observeData() {
        val today = LocalDate.now().toString()
        val sevenDaysLater = LocalDate.now().plusDays(7).toString()

        db.productDao().getAllProducts().observe(this) { products ->
            adapter.submitList(products)
            binding.tvEmptyState.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
        }

        db.productDao().getTotalCount().observe(this) { count ->
            binding.tvTotalCount.text = "$count produtos"
        }

        db.productDao().getExpiredCount(today).observe(this) { count ->
            binding.tvExpiredCount.text = "$count vencidos"
        }

        db.productDao().getCriticalCount(today, sevenDaysLater).observe(this) { count ->
            binding.tvCriticalCount.text = "$count críticos"
        }

        db.productDao().getOutOfStockCount().observe(this) { count ->
            binding.tvOutOfStock.text = "$count sem estoque"
        }
    }

    private fun setupBottomNav() {
        // Theme toggle
        binding.btnTheme.setOnClickListener {
            val isDark = prefs.getBoolean("dark_mode", false)
            prefs.edit().putBoolean("dark_mode", !isDark).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (!isDark) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
            updateThemeIcon()
        }

        // Search
        binding.btnSearch.setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        // Add product
        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, AddProductActivity::class.java))
        }

        // Calendar
        binding.btnCalendar.setOnClickListener {
            startActivity(Intent(this, CalendarActivity::class.java))
        }

        // Logout
        binding.btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun updateThemeIcon() {
        val isDark = prefs.getBoolean("dark_mode", false)
        binding.btnTheme.setImageResource(
            if (isDark) R.drawable.ic_light_mode else R.drawable.ic_dark_mode
        )
    }

    private fun showProductDetail(product: Product) {
        val today = LocalDate.now()
        val expiry = try { LocalDate.parse(product.expiryDate) } catch (e: Exception) { today }
        val days = java.time.temporal.ChronoUnit.DAYS.between(today, expiry)

        val statusText = when {
            days < 0 -> "⛔ VENCIDO há ${-days} dia(s)"
            days == 0L -> "⚠️ VENCE HOJE!"
            days <= 7 -> "🔴 Vence em $days dia(s) - CRÍTICO"
            days <= 30 -> "🟡 Vence em $days dia(s) - ATENÇÃO"
            else -> "🟢 Vence em $days dia(s) - OK"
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
                val intent = Intent(this, AddProductActivity::class.java)
                intent.putExtra("product_id", product.id)
                intent.putExtra("product_name", product.name)
                intent.putExtra("product_brand", product.brand)
                intent.putExtra("product_category", product.category)
                intent.putExtra("product_quantity", product.quantity)
                intent.putExtra("product_unit", product.unit)
                intent.putExtra("product_expiry", product.expiryDate)
                intent.putExtra("product_batch", product.batchNumber)
                intent.putExtra("product_notes", product.notes)
                startActivity(intent)
            }
            .setNegativeButton("Excluir") { _, _ ->
                showDeleteDialog(product)
            }
            .show()
    }

    private fun showDeleteDialog(product: Product) {
        AlertDialog.Builder(this)
            .setTitle("Excluir Produto")
            .setMessage("Deseja excluir '${product.name} (${product.brand})'?")
            .setPositiveButton("Excluir") { _, _ ->
                lifecycleScope.launch {
                    db.productDao().deleteProduct(product)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Sair")
            .setMessage("Deseja deslogar da conta?")
            .setPositiveButton("Sair") { _, _ ->
                prefs.edit().putBoolean("is_logged_in", false).apply()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
