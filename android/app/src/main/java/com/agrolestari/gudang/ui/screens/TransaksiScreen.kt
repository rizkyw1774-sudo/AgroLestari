package com.agrolestari.gudang.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.ui.components.OptionPickerSheet
import com.agrolestari.gudang.ui.components.PickerOption
import com.agrolestari.gudang.ui.theme.AgroAmber
import com.agrolestari.gudang.ui.theme.AgroAmberBg
import com.agrolestari.gudang.ui.theme.AgroAmberBorder
import com.agrolestari.gudang.ui.theme.AgroEmerald
import com.agrolestari.gudang.ui.theme.AgroEmeraldBg
import com.agrolestari.gudang.ui.theme.AgroEmeraldBorder
import com.agrolestari.gudang.ui.theme.AgroOutline
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroPrimaryContainer
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroRedBg
import com.agrolestari.gudang.ui.theme.AgroRedBorder
import com.agrolestari.gudang.ui.theme.AgroSlate500
import com.agrolestari.gudang.ui.theme.AgroSlate700
import com.agrolestari.gudang.ui.theme.AgroSlate900
import com.agrolestari.gudang.util.AgroCsv
import com.agrolestari.gudang.util.AgroFormatters
import com.agrolestari.gudang.util.NativeShareHelper
import kotlin.math.max
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaksiScreen(
    products: List<ProductEntity>,
    transactions: List<StockTransactionEntity>,
    preselectProductId: String,
    preselectMode: String,
    onSubmitTransaction: (
        productId: String,
        mode: String,
        qty: Double,
        timestamp: Long,
        note: String,
        newCost: Long?,
        useWeightedAverageCost: Boolean,
        newPrice: Long?,
        onSuccess: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var mode by remember(preselectMode) { mutableStateOf(if (preselectMode == "MASUK") "MASUK" else "KELUAR") }
    var selectedProductId by remember(preselectProductId, products) {
        mutableStateOf(preselectProductId.ifBlank { products.firstOrNull()?.id ?: "" })
    }
    var qtyText by remember { mutableStateOf("1") }
    var selectedTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var newCostText by remember { mutableStateOf("") }
    var newPriceText by remember { mutableStateOf("") }
    var useWeightedAverage by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var showProductSheet by remember { mutableStateOf(false) }

    var historyFilter by remember { mutableStateOf("SEMUA") }
    var historySearch by remember { mutableStateOf("") }

    val selectedProduct = remember(products, selectedProductId) {
        products.find { it.id == selectedProductId } ?: products.firstOrNull()
    }

    LaunchedEffect(selectedProduct?.id) {
        if (selectedProduct != null) {
            selectedProductId = selectedProduct.id
            newCostText = selectedProduct.cost.toString()
            newPriceText = selectedProduct.price.toString()
        }
    }

    val qtyNum = qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val parsedNewCost = newCostText.toLongOrNull()
    val parsedNewPrice = newPriceText.toLongOrNull()

    val projectedCost: Long = remember(selectedProduct, mode, qtyNum, parsedNewCost, useWeightedAverage) {
        if (selectedProduct == null) return@remember 0L
        if (mode != "MASUK" || parsedNewCost == null) return@remember selectedProduct.cost
        if (!useWeightedAverage || parsedNewCost == selectedProduct.cost) return@remember parsedNewCost
        val oldVal = max(0.0, selectedProduct.stock) * selectedProduct.cost
        val inVal = max(0.0, qtyNum) * parsedNewCost
        val totQty = max(0.0, selectedProduct.stock) + max(0.0, qtyNum)
        if (totQty > 0.0) ((oldVal + inVal) / totQty).roundToLong() else parsedNewCost
    }

    val effectivePrice = if (mode == "MASUK" && parsedNewPrice != null) parsedNewPrice else (selectedProduct?.price ?: 0L)
    val belowCostWarning = mode == "MASUK" && selectedProduct != null && effectivePrice < projectedCost

    val filteredHistory = remember(transactions, historyFilter, historySearch) {
        val q = historySearch.trim().lowercase()
        transactions.filter { t ->
            val matchType = historyFilter == "SEMUA" || t.type == historyFilter
            val matchQuery = q.isEmpty() ||
                t.productName.lowercase().contains(q) ||
                t.productSku.lowercase().contains(q) ||
                t.note.lowercase().contains(q)
            matchType && matchQuery
        }
    }

    val quickNotes = if (mode == "MASUK") {
        listOf("Kiriman Distributor", "Restok Gudang", "Retur Pelanggan")
    } else {
        listOf("Toko Fisik (Pelanggan)", "Pesanan Shopee / Online", "Rusak / Kedaluwarsa")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Catat Mutasi Stok", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)

                    // Mode Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { mode = "KELUAR" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (mode == "KELUAR") AgroRed else Color(0xFFF1F5F9),
                                contentColor = if (mode == "KELUAR") Color.White else AgroSlate700
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stok Keluar", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { mode = "MASUK" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (mode == "MASUK") AgroPrimary else Color(0xFFF1F5F9),
                                contentColor = if (mode == "MASUK") Color.White else AgroSlate700
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stok Masuk", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Product selector button
                    OutlinedButton(
                        onClick = { showProductSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Barang Terpilih", fontSize = 11.sp, color = AgroSlate500)
                            Text(
                                selectedProduct?.let { "${it.sku} · ${it.name}" } ?: "Pilih Barang…",
                                fontWeight = FontWeight.Bold,
                                color = AgroSlate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedProduct != null) {
                                Text(
                                    "Stok saat ini: ${AgroFormatters.formatNumber(selectedProduct.stock)} ${selectedProduct.unit}",
                                    fontSize = 12.sp,
                                    color = AgroPrimary
                                )
                            }
                        }
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                    }

                    // Qty + Quick buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text("Jumlah (${selectedProduct?.unit ?: "unit"})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        listOf(1, 5, 10).forEach { addVal ->
                            OutlinedButton(
                                onClick = {
                                    val cur = qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    qtyText = AgroFormatters.formatNumber(cur + addVal).replace(".", "").replace(",", ".")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("+$addVal", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Date & Time Picker Popup Trigger
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = AgroPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tanggal & Jam Mutasi", fontSize = 10.sp, color = AgroSlate500)
                                Text(AgroFormatters.formatDateTime(selectedTimestamp), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroSlate900)
                            }
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = AgroSlate500, modifier = Modifier.size(18.dp))
                        }
                        TextButton(onClick = { selectedTimestamp = System.currentTimeMillis() }) {
                            Text("Sekarang", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                        }
                    }

                    // New Cost & Price Section for Stok Masuk
                    if (mode == "MASUK" && selectedProduct != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, AgroOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Pembaruan Harga (Stok Masuk)", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = newCostText,
                                        onValueChange = { newCostText = it.filter { c -> c.isDigit() } },
                                        label = { Text("Harga Modal Baru", fontSize = 12.sp) },
                                        supportingText = {
                                            Text("Lama: ${AgroFormatters.formatRupiah(selectedProduct.cost)}", fontSize = 11.sp)
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = newPriceText,
                                        onValueChange = { newPriceText = it.filter { c -> c.isDigit() } },
                                        label = { Text("Harga Jual Baru", fontSize = 12.sp) },
                                        supportingText = {
                                            Text("Lama: ${AgroFormatters.formatRupiah(selectedProduct.price)}", fontSize = 11.sp)
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = useWeightedAverage,
                                        onCheckedChange = { useWeightedAverage = it },
                                        colors = CheckboxDefaults.colors(checkedColor = AgroPrimary)
                                    )
                                    Column {
                                        Text("Hitung rata-rata harga modal (weighted average)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AgroSlate900)
                                        Text(
                                            if (useWeightedAverage) "Modal menjadi: ${AgroFormatters.formatRupiah(projectedCost)}"
                                            else "Gunakan langsung harga modal baru: ${AgroFormatters.formatRupiah(projectedCost)}",
                                            fontSize = 11.sp,
                                            color = AgroPrimary
                                        )
                                    }
                                }

                                if (belowCostWarning) {
                                    Surface(
                                        color = AgroAmberBg,
                                        border = BorderStroke(1.dp, AgroAmberBorder),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Warning, contentDescription = null, tint = AgroAmber, modifier = Modifier.size(18.dp))
                                            Text(
                                                "Perhatian: Harga jual (${AgroFormatters.formatRupiah(effectivePrice)}) lebih rendah dari harga modal (${AgroFormatters.formatRupiah(projectedCost)}).",
                                                fontSize = 11.sp,
                                                color = AgroAmber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Note chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickNotes.forEach { qn ->
                            FilterChip(
                                selected = note == qn,
                                onClick = { note = qn },
                                label = { Text(qn, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AgroPrimaryContainer,
                                    selectedLabelColor = AgroPrimary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Keterangan / Nomor Nota") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = selectedProduct != null && qtyNum > 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = if (mode == "MASUK") AgroPrimary else AgroRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val prod = selectedProduct ?: return@Button
                            onSubmitTransaction(
                                prod.id,
                                mode,
                                qtyNum,
                                selectedTimestamp,
                                note,
                                if (mode == "MASUK") parsedNewCost else null,
                                useWeightedAverage,
                                if (mode == "MASUK") parsedNewPrice else null
                            ) {
                                qtyText = "1"
                                note = ""
                                selectedTimestamp = System.currentTimeMillis()
                            }
                        }
                    ) {
                        Text(
                            if (mode == "MASUK") "Simpan Stok Masuk" else "Simpan Stok Keluar",
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Transaction History Header
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Riwayat Mutasi (${filteredHistory.size})", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                        OutlinedButton(
                            onClick = {
                                val rows = listOf(
                                    listOf("Tanggal", "SKU", "Nama Barang", "Tipe", "Jumlah", "Satuan", "Stok Awal", "Stok Akhir", "Keterangan")
                                ) + filteredHistory.map {
                                    listOf(
                                        AgroFormatters.formatDateTime(it.timestamp),
                                        it.productSku,
                                        it.productName,
                                        it.type,
                                        it.qty,
                                        it.unit,
                                        it.prevStock,
                                        it.newStock,
                                        it.note
                                    )
                                }
                                val csv = AgroCsv.build(rows)
                                NativeShareHelper.shareTextFile(context, "riwayat-mutasi-agro.csv", csv, "text/csv", "Bagikan Riwayat Mutasi CSV")
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV", fontSize = 12.sp)
                        }
                    }

                    OutlinedTextField(
                        value = historySearch,
                        onValueChange = { historySearch = it },
                        placeholder = { Text("Cari nama, SKU, atau catatan…", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("SEMUA" to "Semua", "MASUK" to "Masuk", "KELUAR" to "Keluar", "OPNAME" to "Opname").forEach { (key, lbl) ->
                            FilterChip(
                                selected = historyFilter == key,
                                onClick = { historyFilter = key },
                                label = { Text(lbl, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AgroPrimaryContainer,
                                    selectedLabelColor = AgroPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        items(filteredHistory, key = { it.id }) { trx ->
            val isMasuk = trx.type == "MASUK"
            val isOpname = trx.type == "OPNAME"
            val color = when {
                isOpname -> AgroAmber
                isMasuk -> AgroEmerald
                else -> AgroRed
            }
            val bg = when {
                isOpname -> AgroAmberBg
                isMasuk -> AgroEmeraldBg
                else -> AgroRedBg
            }
            val border = when {
                isOpname -> AgroAmberBorder
                isMasuk -> AgroEmeraldBorder
                else -> AgroRedBorder
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            when {
                                isOpname -> Icons.Default.FactCheck
                                isMasuk -> Icons.Default.ArrowDownward
                                else -> Icons.Default.ArrowUpward
                            },
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(trx.productName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${trx.productSku} · ${AgroFormatters.formatDateTime(trx.timestamp)}", fontSize = 11.sp, color = AgroSlate500)
                        if (trx.note.isNotBlank()) {
                            Text(trx.note, fontSize = 11.sp, color = AgroSlate700, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        val sign = if (trx.qty > 0) "+" else ""
                        Surface(color = bg, border = BorderStroke(1.dp, border), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                "$sign${AgroFormatters.formatNumber(trx.qty)} ${trx.unit}",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${AgroFormatters.formatNumber(trx.prevStock)} → ${AgroFormatters.formatNumber(trx.newStock)}",
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 10.sp,
                            color = AgroSlate500
                        )
                    }
                }
            }
        }
    }

    if (showProductSheet) {
        OptionPickerSheet(
            title = "Pilih Barang",
            options = products.sortedBy { it.name.lowercase() }.map { p ->
                val st = AgroFormatters.getStockStatus(p)
                PickerOption(
                    value = p.id,
                    label = p.name,
                    sku = p.sku,
                    subtitle = "Stok: ${AgroFormatters.formatNumber(p.stock)} ${p.unit} · ${AgroFormatters.stockStatusLabel(p)}",
                    statusColor = when (st) {
                        StockStatus.HABIS -> AgroRed
                        StockStatus.MENIPIS -> AgroAmber
                        StockStatus.AMAN -> AgroEmerald
                    }
                )
            },
            selectedValue = selectedProductId,
            onSelect = { selectedProductId = it },
            onDismiss = { showProductSheet = false }
        )
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = selectedTimestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val pickedMillis = dateState.selectedDateMillis
                    if (pickedMillis != null) {
                        val prevCal = Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
                        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedMillis
                        }
                        val nextCal = Calendar.getInstance().apply {
                            set(
                                utcCal.get(Calendar.YEAR),
                                utcCal.get(Calendar.MONTH),
                                utcCal.get(Calendar.DAY_OF_MONTH),
                                prevCal.get(Calendar.HOUR_OF_DAY),
                                prevCal.get(Calendar.MINUTE),
                                0
                            )
                        }
                        selectedTimestamp = nextCal.timeInMillis
                    }
                    showDatePicker = false
                    showTimePicker = true
                }) {
                    Text("Lanjut Atur Jam", fontWeight = FontWeight.Bold, color = AgroPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val cal = remember(selectedTimestamp) {
            Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
        }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam & Menit", fontWeight = FontWeight.ExtraBold) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                    onClick = {
                        val nextCal = Calendar.getInstance().apply {
                            timeInMillis = selectedTimestamp
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                        }
                        selectedTimestamp = nextCal.timeInMillis
                        showTimePicker = false
                    }
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}
