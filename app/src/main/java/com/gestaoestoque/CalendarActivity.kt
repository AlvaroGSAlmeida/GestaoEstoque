package com.gestaoestoque

import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Observer
import com.gestaoestoque.data.AppDatabase
import com.gestaoestoque.data.Product
import com.gestaoestoque.databinding.ActivityCalendarBinding
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalendarBinding
    private lateinit var prefs: SharedPreferences
    private val db by lazy { AppDatabase.getDatabase(this) }
    private var currentMonth = YearMonth.now()
    private var expiryProducts: List<Product> = emptyList()
    private val storeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)

        binding = ActivityCalendarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupNavigation()
        observeProducts()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Calendário de Validades"
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupNavigation() {
        binding.btnPrevMonth.setOnClickListener {
            currentMonth = currentMonth.minusMonths(1)
            renderCalendar()
        }
        binding.btnNextMonth.setOnClickListener {
            currentMonth = currentMonth.plusMonths(1)
            renderCalendar()
        }
    }

    private fun observeProducts() {
        db.productDao().getAllProducts().observe(this) { products ->
            expiryProducts = products
            renderCalendar()
            renderLegend(products)
        }
    }

    private fun renderCalendar() {
        val monthName = currentMonth.month.getDisplayName(TextStyle.FULL, Locale("pt", "BR"))
            .replaceFirstChar { it.uppercase() }
        binding.tvMonthYear.text = "$monthName ${currentMonth.year}"

        val today = LocalDate.now()
        val firstDay = currentMonth.atDay(1)
        val daysInMonth = currentMonth.lengthOfMonth()
        val startDow = firstDay.dayOfWeek.value % 7 // Sunday=0

        // Build day cells: nulls for padding + days 1..N
        val cells = mutableListOf<LocalDate?>()
        repeat(startDow) { cells.add(null) }
        for (d in 1..daysInMonth) cells.add(currentMonth.atDay(d))

        // Map expiry dates to products
        val expiryMap = mutableMapOf<LocalDate, MutableList<Product>>()
        for (p in expiryProducts) {
            try {
                val date = LocalDate.parse(p.expiryDate, storeFmt)
                if (YearMonth.from(date) == currentMonth) {
                    expiryMap.getOrPut(date) { mutableListOf() }.add(p)
                }
            } catch (e: Exception) { }
        }

        val adapter = CalendarAdapter(cells, today, expiryMap)
        binding.gridCalendar.numColumns = 7
        binding.gridCalendar.adapter = adapter

        binding.gridCalendar.setOnItemClickListener { _, _, position, _ ->
            val date = cells.getOrNull(position) ?: return@setOnItemClickListener
            val products = expiryMap[date] ?: return@setOnItemClickListener
            showDayProducts(date, products)
        }
    }

    private fun renderLegend(products: List<Product>) {
        val today = LocalDate.now()
        val expiredItems = products.filter {
            try { LocalDate.parse(it.expiryDate, storeFmt).isBefore(today) } catch (e: Exception) { false }
        }
        val criticalItems = products.filter {
            try {
                val d = LocalDate.parse(it.expiryDate, storeFmt)
                val days = java.time.temporal.ChronoUnit.DAYS.between(today, d)
                days in 0..7
            } catch (e: Exception) { false }
        }
        val warningItems = products.filter {
            try {
                val d = LocalDate.parse(it.expiryDate, storeFmt)
                val days = java.time.temporal.ChronoUnit.DAYS.between(today, d)
                days in 8..30
            } catch (e: Exception) { false }
        }

        binding.tvExpiredLegend.text  = "⛔ Vencidos: ${expiredItems.size}"
        binding.tvCriticalLegend.text = "🔴 Críticos (≤7d): ${criticalItems.size}"
        binding.tvWarningLegend.text  = "🟡 Atenção (≤30d): ${warningItems.size}"
    }

    private fun showDayProducts(date: LocalDate, products: List<Product>) {
        val displayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val sb = StringBuilder()
        products.forEach { p ->
            sb.appendLine("• ${p.name} (${p.brand})")
            sb.appendLine("  Qtd: ${p.quantity} ${p.unit}  Lote: ${p.batchNumber.ifEmpty { "N/A" }}")
            sb.appendLine()
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Validades em ${date.format(displayFmt)}")
            .setMessage(sb.toString().trim())
            .setPositiveButton("OK", null)
            .show()
    }

    inner class CalendarAdapter(
        private val cells: List<LocalDate?>,
        private val today: LocalDate,
        private val expiryMap: Map<LocalDate, List<Product>>
    ) : BaseAdapter() {

        override fun getCount()    = cells.size
        override fun getItem(i: Int) = cells[i]
        override fun getItemId(i: Int) = i.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(parent.context)
                .inflate(R.layout.item_calendar_day, parent, false)

            val tvDay   = view.findViewById<TextView>(R.id.tvDay)
            val tvDot   = view.findViewById<TextView>(R.id.tvDot)
            val date    = cells[position]

            if (date == null) {
                tvDay.text = ""
                tvDot.visibility = View.GONE
                view.setBackgroundColor(Color.TRANSPARENT)
                return view
            }

            tvDay.text = date.dayOfMonth.toString()

            val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)

            when {
                date == today -> {
                    view.setBackgroundResource(R.drawable.bg_today)
                    tvDay.setTextColor(Color.WHITE)
                }
                else -> {
                    view.setBackgroundColor(Color.TRANSPARENT)
                    tvDay.setTextColor(
                        androidx.core.content.ContextCompat.getColor(parent.context, R.color.text_primary)
                    )
                }
            }

            val productsOnDay = expiryMap[date]
            if (!productsOnDay.isNullOrEmpty()) {
                tvDot.visibility = View.VISIBLE
                val dotColor = when {
                    days < 0  -> Color.parseColor("#F44336")
                    days <= 7 -> Color.parseColor("#FF6D00")
                    days <= 30 -> Color.parseColor("#FFC107")
                    else       -> Color.parseColor("#4CAF50")
                }
                tvDot.setTextColor(dotColor)
            } else {
                tvDot.visibility = View.GONE
            }

            return view
        }
    }
}
