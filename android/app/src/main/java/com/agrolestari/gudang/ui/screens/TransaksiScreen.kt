package com.agrolestari.gudang.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.ui.components.AgroDateRangeDialog
import com.agrolestari.gudang.ui.components.AgroDateRangeTrigger
import com.agrolestari.gudang.ui.components.AgroDateTimeDialog
import com.agrolestari.gudang.ui.components.AgroDateTimeTrigger
import com.agrolestari.gudang.ui.components.AnimatedSlidingPillTabs
import com.agrolestari.gudang.ui.components.OptionPickerSheet
import com.agrolestari.gudang.ui.components.PickerOption
import com.agrolestari.gudang.ui.components.rememberSpringPress
import com.agrolestari.gudang.ui.theme.AgroAmber
import com.agrolestari.gudang.ui.theme.AgroAmberBg
import com.agrolestari.gudang.ui.theme.AgroAmberBorder
import com.agrolestari.gudang.ui.theme.AgroEmerald
import com.agrolestari.gudang.ui.theme.AgroEmeraldBg
import com.agrolestari.gudang.ui.theme.AgroEmeraldBorder
import com.agrolestari.gudang.ui.theme.AgroOutline
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroPrimaryMid
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroRedBg
import com.agrolestari.gudang.ui.theme.AgroRedBorder
import com.agrolestari.gudang.ui.theme.AgroSlate500
import com.agrolestari.gudang.ui.theme.AgroSlate700
import com.agrolestari.gudang.ui.theme.AgroSlate900
import com.agrolestari.gudang.util.AgroCsv
import com.agrolestari.gudang.util.AgroFormatters
import com.agrolestari.gudang.util.NativeShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    var mode by remember { mutableStateOf(if (preselectMode == "MASUK") "MASUK" else "KELUAR") }
    var selectedProductId by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var timestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }
    var showPriceAdjust by remember { mutableStateOf(false) }
    var newCostText by remember { mutableStateOf("") }
    var newPriceText by remember { mutableStateOf("") }
    var useWeightedAvg by remember { mutableStateOf(true) }

    var searchHistory by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("SEMUA") }
    var rangeStart by remember { mutableStateOf<Long?>(null) }
    var rangeEnd by remember { mutableStateOf<Long?>(null) }

    var showProductPicker by remember { mutableStateOf(false) }
    var showTypePicker by remember { mutableStateOf(false) }
    var showDateTimePicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    LaunchedEffect(preselectProductId, preselectMode, products) {
        mode = if (preselectMode == "MASUK") "MASUK" else "KELUAR"
        if (preselectProductId.isNotBlank() && products.any { it.id == preselectProductId }) {
            selectedProductId = preselectProductId
        } else if (selectedProductId.isBlank() && products.isNotEmpty()) {
            selectedProductId = products.first().id
        }
    }

    val selectedProduct = remember(products, selectedProductId) {
        products.firstOrNull { it.id == selectedProductId } ?: products.firstOrNull()
    }

    LaunchedEffect(selectedProduct?.id) {
        selectedProduct?.let {
            newCostText = it.cost.toString()
            newPriceText = it.price.toString()
        }
    }

    val txDayKeys = remember(transactions) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        transactions.map { fmt.format(Date(it.timestamp)) }.toSet()
    }

    val filteredHistory = remember(transactions, searchHistory, typeFilter, rangeStart, rangeEnd) {
        val q = searchHistory.trim().lowercase()
        transactions.filter { trx ->
            val matchType = typeFilter == "SEMUA" || trx.type == typeFilter
            val matchSearch = q.isEmpty() ||
                trx.productName.lowercase().contains(q) ||
                trx.productSku.lowercase().contains(q) ||
                trx.note.lowercase().contains(q)
            val matchStart = rangeStart == null || trx.timestamp >= rangeStart!!
            val matchEnd = rangeEnd == null || trx.timestamp <= rangeEnd!!
            matchType && matchSearch && matchStart && matchEnd
        }
    }

    fun exportHistoryCsv(chooserTitle: String) {
        val rows = mutableListOf<List<Any?>>(
            listOf("Waktu", "Tipe", "SKU", "Nama Barang", "Mutasi", "Satuan", "Stok Awal", "Stok Akhir", "Keterangan")
        )
        filteredHistory.forEach { t ->
            rows.add(
                listOf(
                    AgroFormatters.formatDateTime(t.timestamp),
                    t.type,
                    t.productSku,
                    t.productName,
                    t.qty,
                    t.unit,
                    t.prevStock,
                    t.newStock,
                    t.note
                )
            )
        }
        NativeShareHelper.shareTextFile(
            context = context,
            filename = "riwayat-mutasi-agro-lestari.csv",
            content = AgroCsv.build(rows),
            mimeType = "text/csv",
            chooserTitle = chooserTitle
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth
        val splitTwoCol = widthDp >= 820.dp
        val isWideTable = widthDp >= 600.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (isWideTable) 20.dp else 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val formCard: @Composable () -> Unit = {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AgroOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Catat Pergerakan Stok",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                                Text(
                                    "Pilih tipe barang masuk atau keluar, lalu simpan ke buku mutasi.",
                                    fontSize = 12.5.sp,
                                    color = AgroSlate500
                                )
                            }

                            AnimatedSlidingPillTabs(
                                items = listOf("Stok Masuk", "Stok Keluar"),
                                selectedIndex = if (mode == "MASUK") 0 else 1,
                                onSelect = { idx -> mode = if (idx == 0) "MASUK" else "KELUAR" },
                                containerColor = Color(0xFFF1F5F9),
                                pillColors = listOf(AgroPrimaryMid, AgroRed),
                                selectedTextColor = Color.White,
                                unselectedTextColor = AgroSlate700,
                                height = 44.dp,
                                cornerRadius = 12.dp
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Pilih Barang *", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, AgroOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = products.isNotEmpty()) { showProductPicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            selectedProduct?.name ?: "— Pilih Barang Terlebih Dahulu —",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selectedProduct != null) AgroSlate900 else AgroSlate500,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = AgroSlate500)
                                    }
                                }
                                if (selectedProduct != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, AgroOutline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Stok di gudang: ${selectedProduct.sku}",
                                                fontSize = 12.sp,
                                                color = AgroSlate700
                                            )
                                            Text(
                                                "${AgroFormatters.formatNumber(selectedProduct.stock)} ${selectedProduct.unit}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = AgroPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Jumlah *", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                    OutlinedTextField(
                                        value = qtyText,
                                        onValueChange = { qtyText = it },
                                        placeholder = { Text("0") },
                                        suffix = {
                                            if (selectedProduct != null) {
                                                Text(selectedProduct.unit, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate500)
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = Color(0xFFF8FAFC),
                                            focusedContainerColor = Color.White,
                                            unfocusedBorderColor = AgroOutline
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(54.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1.1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Tanggal & Jam", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                    AgroDateTimeTrigger(
                                        timestamp = timestamp,
                                        onClick = { showDateTimePicker = true },
                                        modifier = Modifier.fillMaxWidth().height(54.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = mode == "MASUK" && selectedProduct != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, AgroOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showPriceAdjust = !showPriceAdjust },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Perbarui Harga Modal / Jual (Opsional)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AgroSlate700
                                            )
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = AgroSlate500,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        if (showPriceAdjust) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = newCostText,
                                                    onValueChange = { newCostText = it.filter { ch -> ch.isDigit() } },
                                                    label = { Text("Harga Modal") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = newPriceText,
                                                    onValueChange = { newPriceText = it.filter { ch -> ch.isDigit() } },
                                                    label = { Text("Harga Jual") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable { useWeightedAvg = !useWeightedAvg }
                                            ) {
                                                Checkbox(
                                                    checked = useWeightedAvg,
                                                    onCheckedChange = { useWeightedAvg = it },
                                                    colors = CheckboxDefaults.colors(checkedColor = AgroPrimary)
                                                )
                                                Text(
                                                    "Hitung rata-rata modal tertimbang otomatis",
                                                    fontSize = 12.sp,
                                                    color = AgroSlate700
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    label = { Text("Keterangan / Tujuan") },
                                    placeholder = {
                                        Text(
                                            if (mode == "MASUK") "Mis: Kiriman supplier..." else "Mis: Terjual kasir / Shopee...",
                                            fontSize = 13.sp
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val quickNotes = if (mode == "MASUK") {
                                    listOf("Restok Supplier", "Retur Pelanggan", "Kiriman Pusat")
                                } else {
                                    listOf("Penjualan Kasir", "Order Shopee/Tokped", "Pengiriman Petani")
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    quickNotes.forEach { qn ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFF1F5F9),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { note = qn }
                                        ) {
                                            Text(
                                                qn,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AgroSlate700,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val submitBg by animateColorAsState(
                                targetValue = if (mode == "MASUK") AgroPrimaryMid else AgroRed,
                                animationSpec = tween(220),
                                label = "trxBtnColor"
                            )
                            val (subSrc, subMod) = rememberSpringPress()
                            Button(
                                enabled = selectedProduct != null,
                                onClick = {
                                    val pid = selectedProduct?.id ?: return@Button
                                    val qNum = qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    onSubmitTransaction(
                                        pid,
                                        mode,
                                        qNum,
                                        timestamp,
                                        note,
                                        if (mode == "MASUK" && showPriceAdjust) newCostText.toLongOrNull() else null,
                                        useWeightedAvg,
                                        if (mode == "MASUK" && showPriceAdjust) newPriceText.toLongOrNull() else null
                                    ) {
                                        qtyText = ""
                                        note = ""
                                        timestamp = System.currentTimeMillis()
                                    }
                                },
                                interactionSource = subSrc,
                                modifier = subMod.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = submitBg)
                            ) {
                                Text(
                                    if (mode == "MASUK") "Simpan Stok Masuk" else "Simpan Stok Keluar",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                val historyCard: @Composable () -> Unit = {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AgroOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        "Buku Riwayat Mutasi Stok",
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AgroSlate900
                                    )
                                    Text(
                                        "${filteredHistory.size} dari ${transactions.size} catatan mutasi",
                                        fontSize = 12.sp,
                                        color = AgroSlate500
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { exportHistoryCsv("Bagikan Riwayat Mutasi") },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Bagikan", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { exportHistoryCsv("Simpan Riwayat Mutasi CSV") },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Unduh CSV", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchHistory,
                                    onValueChange = { searchHistory = it },
                                    placeholder = { Text("Cari barang / SKU / catatan…", fontSize = 12.5.sp) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp)) },
                                    trailingIcon = {
                                        if (searchHistory.isNotEmpty()) {
                                            IconButton(onClick = { searchHistory = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, AgroOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showTypePicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            when (typeFilter) {
                                                "MASUK" -> "Hanya Masuk"
                                                "KELUAR" -> "Hanya Keluar"
                                                "OPNAME" -> "Hanya Opname"
                                                else -> "Semua Tipe"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AgroSlate900
                                        )
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = AgroSlate500, modifier = Modifier.size(16.dp))
                                    }
                                }

                                AgroDateRangeTrigger(
                                    startMillis = rangeStart,
                                    endMillis = rangeEnd,
                                    onClick = { showDateRangePicker = true },
                                    modifier = Modifier.weight(1.2f)
                                )

                                if (searchHistory.isNotEmpty() || typeFilter != "SEMUA" || rangeStart != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AgroRedBg,
                                        border = BorderStroke(1.dp, AgroRedBorder),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                searchHistory = ""
                                                typeFilter = "SEMUA"
                                                rangeStart = null
                                                rangeEnd = null
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Reset filter", tint = AgroRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = AgroOutline)

                            if (filteredHistory.isEmpty()) {
                                Text(
                                    "Tidak ada catatan mutasi sesuai filter.",
                                    fontSize = 13.sp,
                                    color = AgroSlate500,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            } else if (isWideTable) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            Text("WAKTU & KETERANGAN", modifier = Modifier.weight(1.7f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500)
                                            Text("BARANG", modifier = Modifier.weight(1.5f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500)
                                            Text("MUTASI", modifier = Modifier.weight(0.95f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                            Text("STOK AKHIR", modifier = Modifier.weight(1.05f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                        }
                                        HorizontalDivider(color = AgroOutline)
                                        val visibleRows = filteredHistory.take(80)
                                        visibleRows.forEachIndexed { idx, trx ->
                                            HistoryTableRow(trx)
                                            if (idx != visibleRows.lastIndex) {
                                                HorizontalDivider(color = Color(0xFFF1F5F9))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val visibleRows = filteredHistory.take(80)
                                    visibleRows.forEach { trx ->
                                        HistoryMobileRow(trx)
                                    }
                                }
                            }
                        }
                    }
                }

                if (splitTwoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(5f)) { formCard() }
                        Box(modifier = Modifier.weight(7f)) { historyCard() }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        formCard()
                        historyCard()
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showProductPicker) {
        OptionPickerSheet(
            title = "Pilih Barang Gudang",
            options = products.map { p ->
                val color = when {
                    p.stock <= 0.0 -> AgroRed
                    p.stock <= p.minStock -> AgroAmber
                    else -> AgroEmerald
                }
                PickerOption(
                    value = p.id,
                    label = p.name,
                    sku = p.sku,
                    subtitle = "Stok: ${AgroFormatters.formatNumber(p.stock)} ${p.unit} · ${p.category}",
                    statusColor = color
                )
            },
            selectedValue = selectedProduct?.id ?: "",
            onSelect = { selectedProductId = it },
            onDismiss = { showProductPicker = false }
        )
    }

    if (showTypePicker) {
        OptionPickerSheet(
            title = "Filter Tipe Mutasi",
            options = listOf(
                PickerOption("SEMUA", "Semua Tipe Mutasi"),
                PickerOption("MASUK", "Stok Masuk (+)"),
                PickerOption("KELUAR", "Stok Keluar (-)"),
                PickerOption("OPNAME", "Penyesuaian Opname")
            ),
            selectedValue = typeFilter,
            searchable = false,
            onSelect = { typeFilter = it },
            onDismiss = { showTypePicker = false }
        )
    }

    if (showDateTimePicker) {
        AgroDateTimeDialog(
            initialTimestamp = timestamp,
            onConfirm = { timestamp = it },
            onDismiss = { showDateTimePicker = false }
        )
    }

    if (showDateRangePicker) {
        AgroDateRangeDialog(
            initialStart = rangeStart,
            initialEnd = rangeEnd,
            txDayKeys = txDayKeys,
            onConfirm = { s, e ->
                rangeStart = s
                rangeEnd = e
            },
            onDismiss = { showDateRangePicker = false }
        )
    }
}

@Composable
fun HistoryTableRow(trx: StockTransactionEntity) {
    val isOpname = trx.type == "OPNAME"
    val isPositive = trx.qty > 0.0
    val badgeBg = when {
        isOpname -> AgroAmberBg
        isPositive -> AgroEmeraldBg
        else -> AgroRedBg
    }
    val badgeBorder = when {
        isOpname -> AgroAmberBorder
        isPositive -> AgroEmeraldBorder
        else -> AgroRedBorder
    }
    val badgeFg = when {
        isOpname -> AgroAmber
        isPositive -> AgroEmerald
        else -> AgroRed
    }
    val signedText = if (trx.qty > 0.0) "+${AgroFormatters.formatNumber(trx.qty)}" else AgroFormatters.formatNumber(trx.qty)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.7f).padding(end = 8.dp)) {
            Text(
                AgroFormatters.formatDateTime(trx.timestamp),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = AgroSlate900
            )
            Text(
                trx.note,
                fontSize = 11.sp,
                color = AgroSlate500,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(modifier = Modifier.weight(1.5f).padding(end = 8.dp)) {
            Text(
                trx.productName,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = AgroSlate900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                trx.productSku,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                color = AgroSlate500
            )
        }
        Box(modifier = Modifier.weight(0.95f), contentAlignment = Alignment.CenterEnd) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeBorder)
            ) {
                Text(
                    "$signedText ${trx.unit}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1.05f), horizontalAlignment = Alignment.End) {
            Text(
                "${AgroFormatters.formatNumber(trx.newStock)} ${trx.unit}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AgroSlate900
            )
            Text(
                "Dari ${AgroFormatters.formatNumber(trx.prevStock)}",
                fontSize = 10.sp,
                color = AgroSlate500
            )
        }
    }
}

@Composable
fun HistoryMobileRow(trx: StockTransactionEntity) {
    val isOpname = trx.type == "OPNAME"
    val isPositive = trx.qty > 0.0
    val badgeBg = when {
        isOpname -> AgroAmberBg
        isPositive -> AgroEmeraldBg
        else -> AgroRedBg
    }
    val badgeFg = when {
        isOpname -> AgroAmber
        isPositive -> AgroEmerald
        else -> AgroRed
    }
    val signedText = if (trx.qty > 0.0) "+${AgroFormatters.formatNumber(trx.qty)}" else AgroFormatters.formatNumber(trx.qty)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    trx.productName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = AgroSlate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(shape = RoundedCornerShape(7.dp), color = badgeBg) {
                    Text(
                        "$signedText ${trx.unit}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                "${trx.productSku} · ${trx.note}",
                fontSize = 11.5.sp,
                color = AgroSlate700,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(AgroFormatters.formatDateTime(trx.timestamp), fontSize = 11.sp, color = AgroSlate500)
                Text(
                    "${AgroFormatters.formatNumber(trx.prevStock)} → ${AgroFormatters.formatNumber(trx.newStock)} ${trx.unit}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AgroSlate700
                )
            }
        }
    }
}
