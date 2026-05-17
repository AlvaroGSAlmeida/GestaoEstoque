package com.gestaoestoque.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface ProductDao {

    @Query("SELECT * FROM products ORDER BY expiryDate ASC")
    fun getAllProducts(): LiveData<List<Product>>

    @Query("""
        SELECT * FROM products
        WHERE name LIKE :query
           OR brand LIKE :query
           OR batchNumber LIKE :query
           OR category LIKE :query
        ORDER BY expiryDate ASC
    """)
    fun searchProducts(query: String): LiveData<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product)

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("SELECT COUNT(*) FROM products")
    fun getTotalCount(): LiveData<Int>

    @Query("SELECT COUNT(*) FROM products WHERE expiryDate < :today")
    fun getExpiredCount(today: String): LiveData<Int>

    @Query("""
        SELECT COUNT(*) FROM products
        WHERE expiryDate >= :today AND expiryDate <= :sevenDaysLater
    """)
    fun getCriticalCount(today: String, sevenDaysLater: String): LiveData<Int>

    @Query("SELECT COUNT(*) FROM products WHERE quantity = 0")
    fun getOutOfStockCount(): LiveData<Int>

    @Query("SELECT * FROM products WHERE expiryDate >= :from AND expiryDate <= :to ORDER BY expiryDate ASC")
    fun getProductsInRange(from: String, to: String): LiveData<List<Product>>
}
