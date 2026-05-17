package com.gestaoestoque.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.gestaoestoque.R
import com.gestaoestoque.data.Product
import com.gestaoestoque.databinding.ItemProductBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class ProductAdapter(
    private val onItemClick: (Product) -> Unit,
    private val onItemLongClick: (Product) -> Unit
) : ListAdapter<Product, ProductAdapter.ProductViewHolder>(DIFF_CALLBACK) {

    private val displayFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val storeFormatter  = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Product>() {
            override fun areItemsTheSame(oldItem: Product, newItem: Product) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Product, newItem: Product) = oldItem == newItem
        }

        const val EXPIRED   = 0
        const val CRITICAL  = 1   // <= 7 days
        const val WARNING   = 2   // <= 30 days
        const val GOOD      = 3
    }

    fun getExpiryStatus(expiryDateStr: String): Int {
        return try {
            val expiry = LocalDate.parse(expiryDateStr, storeFormatter)
            val today  = LocalDate.now()
            val days   = ChronoUnit.DAYS.between(today, expiry)
            when {
                days < 0  -> EXPIRED
                days <= 7 -> CRITICAL
                days <= 30 -> WARNING
                else       -> GOOD
            }
        } catch (e: Exception) {
            GOOD
        }
    }

    inner class ProductViewHolder(private val binding: ItemProductBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product) {
            binding.tvProductName.text = "${product.name} (${product.brand})"
            binding.tvCategory.text    = product.category
            binding.tvQuantity.text    = "Qtd: ${product.quantity} ${product.unit}"

            val expiryFormatted = try {
                val date = LocalDate.parse(product.expiryDate, storeFormatter)
                "Val: ${date.format(displayFormatter)}"
            } catch (e: Exception) {
                "Val: ${product.expiryDate}"
            }
            binding.tvExpiryDate.text = expiryFormatted

            val status = getExpiryStatus(product.expiryDate)
            val (borderColor, badgeText, badgeColor) = when (status) {
                EXPIRED  -> Triple(Color.parseColor("#F44336"), "VENCIDO", Color.parseColor("#F44336"))
                CRITICAL -> Triple(Color.parseColor("#FF6D00"), "CRÍTICO", Color.parseColor("#FF6D00"))
                WARNING  -> Triple(Color.parseColor("#FFC107"), "ATENÇÃO", Color.parseColor("#FFC107"))
                else     -> Triple(Color.parseColor("#4CAF50"), "OK", Color.parseColor("#4CAF50"))
            }

            binding.viewColorBorder.setBackgroundColor(borderColor)
            binding.tvStatusBadge.text = badgeText
            binding.tvStatusBadge.setBackgroundColor(badgeColor)

            if (!product.batchNumber.isNullOrEmpty()) {
                binding.tvBatch.text = "Lote: ${product.batchNumber}"
                binding.tvBatch.visibility = android.view.View.VISIBLE
            } else {
                binding.tvBatch.visibility = android.view.View.GONE
            }

            binding.root.setOnClickListener { onItemClick(product) }
            binding.root.setOnLongClickListener {
                onItemLongClick(product)
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
