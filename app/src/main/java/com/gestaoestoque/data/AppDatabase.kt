package com.gestaoestoque.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

@Database(entities = [Product::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gestao_estoque_db"
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Seed with sample data
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    seedDatabase(database.productDao())
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun seedDatabase(dao: ProductDao) {
            val today = LocalDate.now()
            dao.insertProduct(Product(name = "Salgadinho", brand = "Ruffles", category = "Salgadinhos", quantity = 10, unit = "un", expiryDate = today.minusDays(56).toString(), batchNumber = "L001"))
            dao.insertProduct(Product(name = "Suco", brand = "Del Valle", category = "Bebidas", quantity = 5, unit = "un", expiryDate = today.plusDays(3).toString(), batchNumber = "L002"))
            dao.insertProduct(Product(name = "Salgadinho", brand = "Fofura", category = "Salgadinhos", quantity = 8, unit = "un", expiryDate = today.plusDays(5).toString(), batchNumber = "L003"))
            dao.insertProduct(Product(name = "Jack Daniels Blue", brand = "Jack Daniels", category = "Bebidas", quantity = 2, unit = "un", expiryDate = today.plusDays(15).toString(), batchNumber = "L004"))
            dao.insertProduct(Product(name = "Salgadinho", brand = "Lay's", category = "Salgadinhos", quantity = 12, unit = "un", expiryDate = today.plusDays(30).toString(), batchNumber = "L005"))
            dao.insertProduct(Product(name = "Salgadinho", brand = "Doritos", category = "Salgadinhos", quantity = 6, unit = "un", expiryDate = today.plusDays(45).toString(), batchNumber = "L006"))
            dao.insertProduct(Product(name = "Água", brand = "Crystal", category = "Bebidas", quantity = 24, unit = "un", expiryDate = today.plusDays(60).toString(), batchNumber = "L007"))
            dao.insertProduct(Product(name = "Refrigerante", brand = "Coca-Cola", category = "Bebidas", quantity = 12, unit = "un", expiryDate = today.plusDays(90).toString(), batchNumber = "L008"))
            dao.insertProduct(Product(name = "Biscoito", brand = "Oreo", category = "Biscoitos", quantity = 20, unit = "un", expiryDate = today.plusDays(120).toString(), batchNumber = "L009"))
            dao.insertProduct(Product(name = "Chocolate", brand = "Lacta", category = "Doces", quantity = 15, unit = "un", expiryDate = today.plusDays(150).toString(), batchNumber = "L010"))
            dao.insertProduct(Product(name = "Iogurte", brand = "Danone", category = "Laticínios", quantity = 8, unit = "un", expiryDate = today.plusDays(7).toString(), batchNumber = "L011"))
            dao.insertProduct(Product(name = "Queijo", brand = "Polenghi", category = "Laticínios", quantity = 5, unit = "un", expiryDate = today.plusDays(14).toString(), batchNumber = "L012"))
        }
    }
}
