package com.agrolestari.gudang.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agrolestari.gudang.data.local.AgroDatabase
import com.agrolestari.gudang.data.local.AgroSeedData
import com.agrolestari.gudang.data.model.AgroTab
import com.agrolestari.gudang.data.model.AutoSnapshotEntity
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
import com.agrolestari.gudang.util.AgroBackupSerializer
import com.agrolestari.gudang.util.AgroFormatters
import com.agrolestari.gudang.util.StockNotificationHelper
import com.agrolestari.gudang.worker.StockAlertScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToLong

enum class KatalogStatusFilter {
    SEMUA, PERLU_RESTOK, AMAN, MENIPIS, HABIS
}

enum class AgroToastType {
    SUCCESS, ERROR, WARNING
}

data class AgroToastData(
    val id: String = java.util.UUID.randomUUID().toString(),
    val message: String,
    val type: AgroToastType = AgroToastType.SUCCESS,
    val subtitle: String? = null,
    val actionLabel: String? = null,
    val actionProductId: String? = null
)

class AgroViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AgroDatabase.getInstance(application)
    private val prefs = application.getSharedPreferences("agro_lestari_prefs", Context.MODE_PRIVATE)

    val products: StateFlow<List<ProductEntity>> = db.productDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<StockTransactionEntity>> = db.transactionDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<SyncReminderEntity>> = db.reminderDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snapshots: StateFlow<List<AutoSnapshotEntity>> = db.snapshotDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeTab = MutableStateFlow(AgroTab.DASHBOARD)
    val activeTab = _activeTab.asStateFlow()

    private val _katalogSearch = MutableStateFlow("")
    val katalogSearch = _katalogSearch.asStateFlow()

    private val _katalogCategory = MutableStateFlow("SEMUA")
    val katalogCategory = _katalogCategory.asStateFlow()

    private val _katalogStatus = MutableStateFlow(KatalogStatusFilter.SEMUA)
    val katalogStatus = _katalogStatus.asStateFlow()

    private val _trxPreselectId = MutableStateFlow("")
    val trxPreselectId = _trxPreselectId.asStateFlow()

    private val _trxPreselectMode = MutableStateFlow("KELUAR")
    val trxPreselectMode = _trxPreselectMode.asStateFlow()

    private val _autoBackupOn = MutableStateFlow(prefs.getBoolean("autobackup_on", true))
    val autoBackupOn = _autoBackupOn.asStateFlow()

    private val _lastBackupTs = MutableStateFlow(prefs.getLong("last_backup_ts", 0L))
    val lastBackupTs = _lastBackupTs.asStateFlow()

    private val _notifDeviceOn = MutableStateFlow(prefs.getBoolean("notif_dev", true))
    val notifDeviceOn = _notifDeviceOn.asStateFlow()

    private val _notifIntervalMin = MutableStateFlow(prefs.getInt("notif_interval_min", 60))
    val notifIntervalMin = _notifIntervalMin.asStateFlow()

    private val _snoozeMap = MutableStateFlow(loadSnoozeMap())
    val snoozeMap = _snoozeMap.asStateFlow()

    private val _toastEvent = MutableSharedFlow<AgroToastData>(extraBufferCapacity = 8)
    val toastEvent = _toastEvent.asSharedFlow()

    val activeAlerts: StateFlow<List<ProductEntity>> = combine(products, _snoozeMap) { list, snz ->
        val now = System.currentTimeMillis()
        list.filter { it.stock <= it.minStock && (snz[it.id] ?: 0L) <= now }
            .sortedBy { it.stock }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        StockNotificationHelper.ensureChannel(application)
        checkAutoSnapshotDue()
        StockAlertScheduler.syncPeriodicSchedule(application)
    }

    fun emitToast(
        message: String,
        type: AgroToastType = AgroToastType.SUCCESS,
        subtitle: String? = null,
        actionLabel: String? = null,
        actionProductId: String? = null
    ) {
        _toastEvent.tryEmit(
            AgroToastData(
                message = message,
                type = type,
                subtitle = subtitle,
                actionLabel = actionLabel,
                actionProductId = actionProductId
            )
        )
    }

    fun navigateTab(tab: AgroTab) {
        _activeTab.value = tab
    }

    fun openKatalogRestock() {
        _katalogSearch.value = ""
        _katalogCategory.value = "SEMUA"
        _katalogStatus.value = KatalogStatusFilter.PERLU_RESTOK
        _activeTab.value = AgroTab.KATALOG
    }

    fun openQuickTransaction(productId: String, mode: String) {
        _trxPreselectId.value = productId
        _trxPreselectMode.value = mode
        _activeTab.value = AgroTab.TRANSAKSI
    }

    fun setKatalogSearch(v: String) { _katalogSearch.value = v }
    fun setKatalogCategory(v: String) { _katalogCategory.value = v }
    fun setKatalogStatus(v: KatalogStatusFilter) { _katalogStatus.value = v }
    fun resetKatalogFilters() {
        _katalogSearch.value = ""
        _katalogCategory.value = "SEMUA"
        _katalogStatus.value = KatalogStatusFilter.SEMUA
    }

    fun saveProduct(
        existingId: String?,
        sku: String,
        name: String,
        category: String,
        unit: String,
        cost: Long,
        price: Long,
        stock: Double,
        minStock: Double,
        location: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanSku = sku.trim().uppercase()
            val cleanName = name.trim()
            if (cleanSku.isEmpty() || cleanName.isEmpty()) {
                emitToast("Kode SKU dan Nama Barang wajib diisi", AgroToastType.ERROR)
                return@launch
            }
            val currentList = db.productDao().getAllOnce()
            val dup = currentList.any { it.sku.equals(cleanSku, ignoreCase = true) && it.id != existingId }
            if (dup) {
                emitToast("Kode SKU \"$cleanSku\" sudah dipakai barang lain", AgroToastType.ERROR)
                return@launch
            }

            val roundedStock = (stock * 1000.0).roundToLong() / 1000.0
            val roundedMin = (minStock.coerceAtLeast(0.0) * 1000.0).roundToLong() / 1000.0
            val id = existingId ?: AgroFormatters.generateId("prod")
            val entity = ProductEntity(
                id = id,
                sku = cleanSku,
                name = cleanName,
                category = category.trim().ifEmpty { "Lainnya" },
                unit = unit.trim().ifEmpty { "pcs" },
                cost = cost.coerceAtLeast(0L),
                price = price.coerceAtLeast(0L),
                stock = roundedStock.coerceAtLeast(0.0),
                minStock = roundedMin,
                location = location.trim()
            )
            db.productDao().upsert(entity)

            if (existingId == null && roundedStock > 0.0) {
                db.transactionDao().insert(
                    StockTransactionEntity(
                        id = AgroFormatters.generateId("trx"),
                        timestamp = System.currentTimeMillis(),
                        productId = id,
                        productSku = cleanSku,
                        productName = cleanName,
                        unit = entity.unit,
                        type = "MASUK",
                        qty = roundedStock,
                        prevStock = 0.0,
                        newStock = roundedStock,
                        note = "Stok Awal Input Barang Baru"
                    )
                )
            }
            emitToast(if (existingId != null) "Data barang diperbarui" else "\"$cleanName\" ditambahkan")
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.productDao().deleteById(product.id)
            emitToast("\"${product.name}\" telah dihapus")
        }
    }

    fun submitTransaction(
        productId: String,
        mode: String, // "MASUK" or "KELUAR"
        qty: Double,
        timestamp: Long,
        note: String,
        newCost: Long? = null,
        useWeightedAverageCost: Boolean = false,
        newPrice: Long? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = db.productDao().getById(productId)
            if (target == null) {
                emitToast("Pilih barang terlebih dahulu", AgroToastType.ERROR)
                return@launch
            }
            val cleanQty = (qty * 1000.0).roundToLong() / 1000.0
            if (cleanQty <= 0.0) {
                emitToast("Jumlah barang harus lebih dari 0", AgroToastType.ERROR)
                return@launch
            }
            if (mode == "KELUAR" && cleanQty > target.stock) {
                emitToast(
                    "Stok tidak cukup! Sisa ${target.name} hanya ${AgroFormatters.formatNumber(target.stock)} ${target.unit}",
                    AgroToastType.ERROR
                )
                return@launch
            }

            val prevStock = target.stock
            val newStock = if (mode == "MASUK") {
                ((prevStock + cleanQty) * 1000.0).roundToLong() / 1000.0
            } else {
                ((prevStock - cleanQty) * 1000.0).roundToLong() / 1000.0
            }
            val signedDelta = if (mode == "MASUK") cleanQty else -cleanQty

            var updatedCost = target.cost
            var updatedPrice = target.price
            val priceUpdates = mutableListOf<String>()

            if (mode == "MASUK") {
                if (newCost != null && newCost >= 0L && newCost != target.cost) {
                    if (useWeightedAverageCost) {
                        val existingVal = max(0.0, prevStock) * target.cost
                        val incomingVal = cleanQty * newCost
                        updatedCost = if (newStock > 0.0) ((existingVal + incomingVal) / newStock).roundToLong() else newCost
                        priceUpdates.add("Modal rata-rata: ${AgroFormatters.formatRupiah(updatedCost)}")
                    } else {
                        updatedCost = newCost
                        priceUpdates.add("Modal baru: ${AgroFormatters.formatRupiah(updatedCost)}")
                    }
                }
                if (newPrice != null && newPrice >= 0L && newPrice != target.price) {
                    updatedPrice = newPrice
                    priceUpdates.add("Harga jual baru: ${AgroFormatters.formatRupiah(updatedPrice)}")
                }
            }

            val baseNote = note.trim().ifEmpty { if (mode == "MASUK") "Stok Masuk" else "Stok Keluar" }
            val finalNote = if (priceUpdates.isNotEmpty()) "$baseNote (${priceUpdates.joinToString(" · ")})" else baseNote

            db.productDao().upsert(target.copy(stock = newStock, cost = updatedCost, price = updatedPrice))
            db.transactionDao().insert(
                StockTransactionEntity(
                    id = AgroFormatters.generateId("trx"),
                    timestamp = timestamp,
                    productId = target.id,
                    productSku = target.sku,
                    productName = target.name,
                    unit = target.unit,
                    type = mode,
                    qty = signedDelta,
                    prevStock = prevStock,
                    newStock = newStock,
                    note = finalNote
                )
            )

            if (newStock <= target.minStock) {
                if (_notifDeviceOn.value) {
                    val statusWord = if (newStock <= 0.0) "habis" else "menipis"
                    StockNotificationHelper.showLowStockNotification(
                        getApplication(),
                        "Stok $statusWord: ${target.name}",
                        "Sisa ${AgroFormatters.formatNumber(newStock)} ${target.unit} · min ${AgroFormatters.formatNumber(target.minStock)} ${target.unit}"
                    )
                }
                emitToast(
                    message = "Stok ${if (newStock <= 0.0) "Habis" else "Menipis"}: ${target.name}",
                    type = AgroToastType.WARNING,
                    subtitle = "Sisa ${AgroFormatters.formatNumber(newStock)} ${target.unit} (batas min ${AgroFormatters.formatNumber(target.minStock)})",
                    actionLabel = "Restok",
                    actionProductId = target.id
                )
            } else {
                emitToast(
                    message = "Stok ${if (mode == "MASUK") "Masuk" else "Keluar"} disimpan",
                    type = AgroToastType.SUCCESS,
                    subtitle = "${target.name} · Sisa ${AgroFormatters.formatNumber(newStock)} ${target.unit}"
                )
            }
            onSuccess()
        }
    }

    fun submitOpname(
        productId: String,
        actualStock: Double,
        reason: String,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
        onDone: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = db.productDao().getById(productId) ?: return@launch
            val cleanActual = (actualStock.coerceAtLeast(0.0) * 1000.0).roundToLong() / 1000.0
            val diff = ((cleanActual - target.stock) * 1000.0).roundToLong() / 1000.0
            if (diff == 0.0) {
                emitToast("Stok fisik sama persis dengan sistem")
                return@launch
            }
            val fullNote = "Opname ($reason)" + if (note.isNotBlank()) " — ${note.trim()}" else ""
            db.productDao().upsert(target.copy(stock = cleanActual))
            db.transactionDao().insert(
                StockTransactionEntity(
                    id = AgroFormatters.generateId("trx"),
                    timestamp = timestamp,
                    productId = target.id,
                    productSku = target.sku,
                    productName = target.name,
                    unit = target.unit,
                    type = "OPNAME",
                    qty = diff,
                    prevStock = target.stock,
                    newStock = cleanActual,
                    note = fullNote
                )
            )
            emitToast("Stok opname \"${target.name}\" disesuaikan ke ${AgroFormatters.formatNumber(cleanActual)} ${target.unit}")
            onDone()
        }
    }

    fun applyBatchTransfer(items: List<Triple<String, Double, String>>) {
        viewModelScope.launch(Dispatchers.IO) {
            var offset = 0L
            val baseTs = System.currentTimeMillis()
            for ((prodId, delta, note) in items) {
                val p = db.productDao().getById(prodId) ?: continue
                val prev = p.stock
                val next = ((prev + delta) * 1000.0).roundToLong() / 1000.0
                db.productDao().upsert(p.copy(stock = next))
                db.transactionDao().insert(
                    StockTransactionEntity(
                        id = AgroFormatters.generateId("trx"),
                        timestamp = baseTs + offset++,
                        productId = p.id,
                        productSku = p.sku,
                        productName = p.name,
                        unit = p.unit,
                        type = if (delta >= 0.0) "MASUK" else "KELUAR",
                        qty = delta,
                        prevStock = prev,
                        newStock = next,
                        note = note
                    )
                )
            }
        }
    }

    fun upsertBatchCatalog(items: List<ProductEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            db.productDao().insertAll(items)
            emitToast("Sinkronisasi katalog selesai (${items.size} barang)")
        }
    }

    fun addReminder(text: String, remindInMinutes: Int? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val clean = text.trim()
            if (clean.isEmpty()) return@launch
            val id = AgroFormatters.generateId("rem")
            db.reminderDao().insert(SyncReminderEntity(id, clean, false))
            if (remindInMinutes != null && remindInMinutes > 0) {
                StockAlertScheduler.scheduleCustomReminder(getApplication(), id, clean, remindInMinutes)
                emitToast("Catatan & pengingat notifikasi HP dijadwalkan")
            } else {
                emitToast("Catatan pengingat ditambahkan")
            }
        }
    }

    fun toggleReminder(item: SyncReminderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextDone = !item.done
            db.reminderDao().update(item.copy(done = nextDone))
            if (nextDone) {
                StockAlertScheduler.cancelCustomReminder(getApplication(), item.id)
            }
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.reminderDao().deleteById(id)
            StockAlertScheduler.cancelCustomReminder(getApplication(), id)
        }
    }

    fun snoozeProductAlert(productId: String) {
        val next = _snoozeMap.value.toMutableMap()
        next[productId] = System.currentTimeMillis() + 86400000L
        _snoozeMap.value = next
        saveSnoozeMap(next)
    }

    fun unsnoozeProductAlert(productId: String) {
        val next = _snoozeMap.value.toMutableMap()
        next.remove(productId)
        _snoozeMap.value = next
        saveSnoozeMap(next)
    }

    fun setDeviceNotifEnabled(enabled: Boolean) {
        _notifDeviceOn.value = enabled
        prefs.edit().putBoolean("notif_dev", enabled).apply()
        StockAlertScheduler.syncPeriodicSchedule(getApplication())
        if (enabled && StockNotificationHelper.hasNotificationPermission(getApplication())) {
            StockNotificationHelper.showTestNotification(
                getApplication(),
                activeAlerts.value.size,
                reminders.value.count { !it.done }
            )
        }
    }

    fun setNotifIntervalMinutes(minutes: Int) {
        _notifIntervalMin.value = minutes
        prefs.edit().putInt("notif_interval_min", minutes).apply()
        StockAlertScheduler.syncPeriodicSchedule(getApplication())
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        _autoBackupOn.value = enabled
        prefs.edit().putBoolean("autobackup_on", enabled).apply()
    }

    fun markManualBackupDone() {
        val now = System.currentTimeMillis()
        _lastBackupTs.value = now
        prefs.edit().putLong("last_backup_ts", now).apply()
    }

    fun createSnapshot(kind: String, notifyUser: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val prods = db.productDao().getAllOnce()
            val trxs = db.transactionDao().getAllOnce()
            val rems = db.reminderDao().getAllOnce()
            val json = AgroBackupSerializer.toJson(prods, trxs, rems)
            val now = System.currentTimeMillis()
            db.snapshotDao().insert(AutoSnapshotEntity(now, kind, prods.size, trxs.size, json))
            db.snapshotDao().trimOldKeepThree()
            if (kind != "safety") {
                prefs.edit().putLong("last_autobackup_ts", now).apply()
            }
            if (notifyUser) emitToast("Cadangan berhasil disimpan di perangkat")
        }
    }

    private fun checkAutoSnapshotDue() {
        if (!_autoBackupOn.value) return
        val last = prefs.getLong("last_autobackup_ts", 0L)
        val fourDaysMs = 4L * 86400000L
        if (last == 0L || System.currentTimeMillis() - last >= fourDaysMs) {
            viewModelScope.launch(Dispatchers.IO) {
                val prods = db.productDao().getAllOnce()
                if (prods.isNotEmpty()) {
                    createSnapshot("auto", notifyUser = false)
                }
            }
        }
    }

    fun restoreFromJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = AgroBackupSerializer.parseJson(rawJson)
            if (parsed == null) {
                emitToast("Format file backup tidak valid", AgroToastType.ERROR)
                return@launch
            }
            createSnapshot("safety", notifyUser = false)
            db.productDao().clearAll()
            db.transactionDao().clearAll()
            db.reminderDao().clearAll()
            db.productDao().insertAll(parsed.products)
            db.transactionDao().insertAll(parsed.transactions)
            db.reminderDao().insertAll(parsed.reminders)
            emitToast("Data berhasil dipulihkan (${parsed.products.size} barang)")
        }
    }

    fun resetFactory() {
        viewModelScope.launch(Dispatchers.IO) {
            createSnapshot("safety", notifyUser = false)
            db.productDao().clearAll()
            db.transactionDao().clearAll()
            db.reminderDao().clearAll()
            AgroDatabase.seedInitialData(db)
            emitToast("Data dikembalikan ke contoh bawaan")
        }
    }

    fun getAllCategories(currentProducts: List<ProductEntity>): List<String> {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (c in AgroSeedData.defaultCategories + currentProducts.map { it.category }) {
            val trimmed = c.trim()
            if (trimmed.isNotEmpty() && seen.add(trimmed.lowercase())) {
                result.add(trimmed)
            }
        }
        return result
    }

    fun getAllUnits(currentProducts: List<ProductEntity>): List<String> {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (u in AgroSeedData.defaultUnits + currentProducts.map { it.unit }) {
            val trimmed = u.trim()
            if (trimmed.isNotEmpty() && seen.add(trimmed.lowercase())) {
                result.add(trimmed)
            }
        }
        return result
    }

    private fun loadSnoozeMap(): Map<String, Long> {
        val raw = prefs.getString("notif_snz", null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Long>()
            for (k in obj.keys()) {
                map[k] = obj.optLong(k, 0L)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveSnoozeMap(map: Map<String, Long>) {
        val obj = JSONObject()
        for ((k, v) in map) obj.put(k, v)
        prefs.edit().putString("notif_snz", obj.toString()).apply()
    }
}
