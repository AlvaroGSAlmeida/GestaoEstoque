package com.gestaoestoque.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val brand: String,
    val category: String,
    val quantity: Int,
    val unit: String,
    val expiryDate: String,   // formato "yyyy-MM-dd"
    val batchNumber: String = "",
    val notes: String = ""
)
