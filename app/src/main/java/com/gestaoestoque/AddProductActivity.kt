package com.gestaoestoque

import android.app.DatePickerDialog
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.gestaoestoque.data.AppDatabase
import com.gestaoestoque.data.Product
import com.gestaoestoque.databinding.ActivityAddProductBinding
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

class AddProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddProductBinding
    private lateinit var prefs: SharedPreferences
    private val db by lazy { AppDatabase.getDatabase(this) }
    private var editingProductId: Long = -1L
    private var selectedDate: LocalDate? = null
    private val displayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val storeFmt   = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private val categories = listOf(
        "Alimentos", "Bebidas", "Biscoitos", "Chocolates", "Doces",
        "Frios", "Higiene", "Laticínios", "Limpeza", "Salgadinhos", "Outros"
    )

    private val units = listOf("un", "kg", "g", "L", "mL", "cx", "pct", "dz")

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)

        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupSpinners()
        setupDatePicker()
        loadEditData()
        setupSaveButton()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupSpinners() {
        val catAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCategory.adapter = catAdapter

        val unitAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, units)
        unitAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerUnit.adapter = unitAdapter
    }

    private fun setupDatePicker() {
        binding.btnPickDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    selectedDate = LocalDate.of(year, month + 1, day)
                    binding.tvSelectedDate.text = selectedDate!!.format(displayFmt)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun loadEditData() {
        editingProductId = intent.getLongExtra("product_id", -1L)
        if (editingProductId != -1L) {
            supportActionBar?.title = "Editar Produto"
            binding.etName.setText(intent.getStringExtra("product_name") ?: "")
            binding.etBrand.setText(intent.getStringExtra("product_brand") ?: "")
            binding.etQuantity.setText(intent.getIntExtra("product_quantity", 1).toString())
            binding.etBatch.setText(intent.getStringExtra("product_batch") ?: "")
            binding.etNotes.setText(intent.getStringExtra("product_notes") ?: "")

            val cat = intent.getStringExtra("product_category") ?: ""
            val catIdx = categories.indexOf(cat)
            if (catIdx >= 0) binding.spinnerCategory.setSelection(catIdx)

            val unit = intent.getStringExtra("product_unit") ?: "un"
            val unitIdx = units.indexOf(unit)
            if (unitIdx >= 0) binding.spinnerUnit.setSelection(unitIdx)

            val expiryStr = intent.getStringExtra("product_expiry") ?: ""
            if (expiryStr.isNotEmpty()) {
                try {
                    selectedDate = LocalDate.parse(expiryStr, storeFmt)
                    binding.tvSelectedDate.text = selectedDate!!.format(displayFmt)
                } catch (e: Exception) { /* ignore */ }
            }
        } else {
            supportActionBar?.title = "Cadastrar Produto"
        }
    }

    private fun setupSaveButton() {
        binding.btnSave.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val brand = binding.etBrand.text.toString().trim()
            val quantityStr = binding.etQuantity.text.toString().trim()
            val category = binding.spinnerCategory.selectedItem.toString()
            val unit = binding.spinnerUnit.selectedItem.toString()
            val batch = binding.etBatch.text.toString().trim()
            val notes = binding.etNotes.text.toString().trim()

            if (name.isEmpty()) { binding.tilName.error = "Informe o nome"; return@setOnClickListener }
            if (brand.isEmpty()) { binding.tilBrand.error = "Informe a marca"; return@setOnClickListener }
            if (quantityStr.isEmpty()) { binding.tilQuantity.error = "Informe a quantidade"; return@setOnClickListener }
            if (selectedDate == null) { Toast.makeText(this, "Selecione a data de validade", Toast.LENGTH_SHORT).show(); return@setOnClickListener }

            val quantity = quantityStr.toIntOrNull() ?: 0
            val product = Product(
                id = if (editingProductId != -1L) editingProductId else 0L,
                name = name,
                brand = brand,
                category = category,
                quantity = quantity,
                unit = unit,
                expiryDate = selectedDate!!.format(storeFmt),
                batchNumber = batch,
                notes = notes
            )

            lifecycleScope.launch {
                db.productDao().insertProduct(product)
                runOnUiThread {
                    val msg = if (editingProductId != -1L) "Produto atualizado!" else "Produto cadastrado!"
                    Toast.makeText(this@AddProductActivity, msg, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }
}
