package com.agrolestari.gudang.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.agrolestari.gudang.data.model.AutoSnapshotEntity
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ProductEntity::class,
        StockTransactionEntity::class,
        SyncReminderEntity::class,
        AutoSnapshotEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AgroDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun transactionDao(): TransactionDao
    abstract fun reminderDao(): ReminderDao
    abstract fun snapshotDao(): SnapshotDao

    companion object {
        @Volatile
        private var INSTANCE: AgroDatabase? = null

        fun getInstance(context: Context): AgroDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AgroDatabase::class.java,
                    "agro_lestari_native.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val database = getInstance(context)
                                seedInitialData(database)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedInitialData(db: AgroDatabase) {
            db.productDao().insertAll(AgroSeedData.initialProducts())
            db.transactionDao().insertAll(AgroSeedData.initialTransactions())
            db.reminderDao().insertAll(AgroSeedData.initialReminders())
        }
    }
}

object AgroSeedData {
    val defaultCategories = listOf(
        "Pupuk", "Benih", "Pestisida", "Herbisida", "Fungisida",
        "Alat Pertanian", "Pakan Ternak", "Obat Hewan",
        "Media Tanam", "Irigasi & Selang", "Lainnya"
    )

    val coreCategories = listOf("Pupuk", "Benih", "Pestisida", "Alat Pertanian")

    val defaultUnits = listOf(
        "sak", "karung", "kg", "gram", "ons", "ton", "liter", "ml",
        "botol", "pouch", "sachet", "kaleng", "jerigen", "dus", "pak",
        "lusin", "rol", "meter", "pcs", "unit", "set", "ikat", "bal"
    )

    fun initialProducts(): List<ProductEntity> = listOf(
        ProductEntity("prod-1", "PPK-001", "Pupuk Urea Subsidi 50kg", "Pupuk", "sak", 115000, 135000, 45.0, 15.0, "Rak Gudang A1"),
        ProductEntity("prod-2", "PPK-002", "Pupuk NPK Mutiara 16-16-16 (1kg)", "Pupuk", "kg", 14500, 18000, 8.0, 15.0, "Rak Depan B2"),
        ProductEntity("prod-3", "BNH-001", "Benih Jagung Hibrida Manggala F1 (Small Pouch)", "Benih", "pouch", 38000, 48000, 24.0, 10.0, "Etalase Benih C1 (Cek stok fisik sebelum proses Shopee)"),
        ProductEntity("prod-4", "BNH-002", "Benih Cabai Rawit Dewata 43 F1", "Benih", "pouch", 28000, 35000, 4.0, 8.0, "Etalase Benih C1"),
        ProductEntity("prod-5", "BNH-003", "Benih Padi Inpari 32 (5kg)", "Benih", "sak", 62000, 75000, 30.0, 10.0, "Gudang Bawah A3"),
        ProductEntity("prod-6", "PST-001", "Herbisida Roundup 486 SL (1 Liter)", "Pestisida", "liter", 78000, 95000, 18.0, 10.0, "Rak Kimia D1"),
        ProductEntity("prod-7", "PST-002", "Insektisida Regent 50 SC (100ml)", "Pestisida", "botol", 32000, 40000, 0.0, 6.0, "Rak Kimia D2"),
        ProductEntity("prod-8", "PST-003", "Fungisida Antracol 70 WP (250gr)", "Pestisida", "pcs", 36000, 45000, 12.0, 5.0, "Rak Kimia D2"),
        ProductEntity("prod-9", "ALT-001", "Tangki Sprayer Elektrik 16 Liter", "Alat Pertanian", "pcs", 385000, 465000, 6.0, 3.0, "Area Pajang Alat E1"),
        ProductEntity("prod-10", "ALT-002", "Gunting Pangkas Dahan & Ranting Baja", "Alat Pertanian", "pcs", 25000, 38000, 15.0, 5.0, "Rak Alat E2")
    )

    fun initialTransactions(): List<StockTransactionEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            StockTransactionEntity("trx-101", now - 86400000L * 2, "prod-1", "PPK-001", "Pupuk Urea Subsidi 50kg", "sak", "MASUK", 20.0, 25.0, 45.0, "Distributor Pupuk Kalimantan — Nota #8812"),
            StockTransactionEntity("trx-102", now - (86400000L * 3) / 2, "prod-3", "BNH-001", "Benih Jagung Hibrida Manggala F1 (Small Pouch)", "pouch", "KELUAR", -6.0, 30.0, 24.0, "Pesanan Shopee / Online — Resi SPX9948120"),
            StockTransactionEntity("trx-103", now - 3600000L * 5, "prod-7", "PST-002", "Insektisida Regent 50 SC (100ml)", "botol", "KELUAR", -4.0, 4.0, 0.0, "Toko Fisik (Pelanggan Langsung) — Pak Haji Ridwan"),
            StockTransactionEntity("trx-104", now - 3600000L * 2, "prod-2", "PPK-002", "Pupuk NPK Mutiara 16-16-16 (1kg)", "kg", "KELUAR", -7.0, 15.0, 8.0, "Toko Fisik (Pelanggan Langsung) — Penjualan pagi")
        )
    }

    fun initialReminders(): List<SyncReminderEntity> = listOf(
        SyncReminderEntity("rem-1", "Cek fisik Benih Jagung Manggala F1 di Etalase C1 sebelum klik \"Atur Pengiriman\" di Shopee.", false),
        SyncReminderEntity("rem-2", "Order ulang Insektisida Regent 50 SC (Stok Habis) & Pupuk NPK Mutiara 1kg ke sales distributor.", false)
    )
}
