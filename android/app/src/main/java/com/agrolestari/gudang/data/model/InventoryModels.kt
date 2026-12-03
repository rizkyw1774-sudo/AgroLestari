package com.agrolestari.gudang.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AgroTab(val label: String, val shortLabel: String) {
    DASHBOARD("Beranda & Ringkasan", "Beranda"),
    KATALOG("Katalog Barang", "Katalog"),
    TRANSAKSI("Stok Masuk / Keluar", "Mutasi"),
    OPNAME("Cek Fisik (Opname)", "Opname"),
    LAPORAN("Laporan & Backup", "Laporan")
}

enum class TransactionType {
    MASUK, KELUAR, OPNAME
}

enum class StockStatus(val label: String) {
    AMAN("Aman"),
    MENIPIS("Menipis"),
    HABIS("Habis")
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val sku: String,
    val name: String,
    val category: String,
    val unit: String,
    val cost: Long,
    val price: Long,
    val stock: Double,
    val minStock: Double,
    val location: String
)

@Entity(tableName = "stock_transactions")
data class StockTransactionEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val productId: String,
    val productSku: String,
    val productName: String,
    val unit: String,
    val type: String, // "MASUK", "KELUAR", "OPNAME"
    val qty: Double,
    val prevStock: Double,
    val newStock: Double,
    val note: String
)

@Entity(tableName = "sync_reminders")
data class SyncReminderEntity(
    @PrimaryKey val id: String,
    val text: String,
    val done: Boolean
)

@Entity(tableName = "auto_snapshots")
data class AutoSnapshotEntity(
    @PrimaryKey val ts: Long,
    val kind: String, // "auto", "manual", "safety"
    val productCount: Int,
    val transactionCount: Int,
    val json: String
)

data class CategoryBreakdown(
    val category: String,
    val count: Int,
    val totalValue: Long
)
