package com.agrolestari.gudang.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
import com.agrolestari.gudang.data.model.StockTransactionEntity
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
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpnameScreen(
    products: List<ProductEntity>,
    transactions: List<StockTransactionEntity>,
    onSubmitOpname: (
        productId: String,
        actualStock: Double,
        reason: String,
        note: String,
        timestamp: Long,
        onDone: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val reasons = remember {
        listOf(
            "Penyesuaian Hitung Fisik Rutin",
            "Salah Catat / Terlewat Saat Ramai",
            "Susut / Kemasan Bocor / Rusak",
            "Barang Ketemu di Gudang",
            "Lainnya"
        )
    }
    val quickNotes = remember {
        listOf(
            "Hitung ulang rak harian",
            "Barang ketemu di rak belakang",
            "Kemasan rusak / bocor"
        )
    }

    var selectedId by remember(products) { mutableStateOf(products.firstOrNull()?.id ?: "") }
    val selected = remember(products, selectedId) {
        products.find { it.id == selectedId } ?: products.firstOrNull()
    }
    var actualText by remember { mutableStateOf("") }
    var selectedTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf(reasons.first()) }
    var note by remember { mutableStateOf("") }
    var showProductSheet by remember { mutableStateOf(false) }
    var showReasonSheet by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    var historyFilter by remember { mutableStateOf("SEMUA") }
    var historySearch by remember { mutableStateOf("") }

    LaunchedEffect(selected?.id) {
        if (selected != null) {
            selectedId = selected.id
            actualText = AgroFormatters.formatNumber(selected.stock).replace(".", "").replace(",", ".")
        }
    }

    val actualVal = actualText.replace(",", ".").toDoubleOrNull()
    val diff = if (selected != null && actualVal != null) {
        ((actualVal.coerceAtLeast(0.0) - selected.stock) * 1000.0).roundToLong() / 1000.0
    } else 0.0

    val opnameHistory = remember(transactions, historyFilter, historySearch) {
        val q = historySearch.trim().lowercase()
        transactions.filter { t ->
            if (t.type != "OPNAME") return@filter false
            val matchDiff = when (historyFilter) {
                "LEBIH" -> t.qty > 0.0
                "KURANG" -> t.qty < 0.0
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                t.productName.lowercase().contains(q) ||
                t.productSku.lowercase().contains(q) ||
                t.note.lowercase().contains(q)
            matchDiff && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Opname Input Card (matches TransaksiScreen card layout)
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
                    Text(
                        "Catat Cek Fisik (Opname)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AgroSlate900
                    )

                    // Mode indicator banner matching Mutasi top bar
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AgroAmberBg,
                        border = BorderStroke(1.dp, AgroAmberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.FactCheck,
                                contentDescription = null,
                                tint = AgroAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    "Mode Penyesuaian Stok Nyata",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                                Text(
                                    "Samakan catatan sistem dengan stok fisik di rak gudang.",
                                    fontSize = 11.sp,
                                    color = AgroSlate700
                                )
                            }
                        }
                    }

                    // Product selector button (identical layout to TransaksiScreen)
                    OutlinedButton(
                        onClick = { showProductSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Barang Terpilih", fontSize = 11.sp, color = AgroSlate500)
                            Text(
                                selected?.let { "${it.sku} · ${it.name}" } ?: "Pilih Barang…",
                                fontWeight = FontWeight.Bold,
                                color = AgroSlate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selected != null) {
                                Text(
                                    "Stok tercatat sistem: ${AgroFormatters.formatNumber(selected.stock)} ${selected.unit}",
                                    fontSize = 12.sp,
                                    color = AgroPrimary
                                )
                            }
                        }
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                    }

                    // Physical Qty + Quick Adjust buttons (mirrors TransaksiScreen Qty row)
                    if (selected != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = actualText,
                                onValueChange = { actualText = it },
                                label = { Text("Fisik Nyata (${selected.unit})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val cur = actualText.replace(",", ".").toDoubleOrNull() ?: selected.stock
                                    val next = max(0.0, cur - 1.0)
                                    actualText = AgroFormatters.formatNumber(next).replace(".", "").replace(",", ".")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("-1", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    actualText = AgroFormatters.formatNumber(selected.stock).replace(".", "").replace(",", ".")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val cur = actualText.replace(",", ".").toDoubleOrNull() ?: selected.stock
                                    actualText = AgroFormatters.formatNumber(cur + 1.0).replace(".", "").replace(",", ".")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("+1", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Date & Time Picker Popup Trigger (mirrors TransaksiScreen)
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
                                    Text("Tanggal & Jam Opname", fontSize = 10.sp, color = AgroSlate500)
                                    Text(
                                        AgroFormatters.formatDateTime(selectedTimestamp),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AgroSlate900
                                    )
                                }
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = AgroSlate500, modifier = Modifier.size(18.dp))
                            }
                            TextButton(onClick = { selectedTimestamp = System.currentTimeMillis() }) {
                                Text("Sekarang", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                            }
                        }

                        AnimatedVisibility(visible = actualVal != null) {
                            val diffBg = when {
                                diff > 0.0 -> AgroEmeraldBg
                                diff < 0.0 -> AgroRedBg
                                else -> Color(0xFFF1F5F9)
                            }
                            val diffBorder = when {
                                diff > 0.0 -> AgroEmeraldBorder
                                diff < 0.0 -> AgroRedBorder
                                else -> AgroOutline
                            }
                            val diffColor = when {
                                diff > 0.0 -> AgroEmerald
                                diff < 0.0 -> AgroRed
                                else -> AgroSlate700
                            }
                            Surface(
                                color = diffBg,
                                border = BorderStroke(1.dp, diffBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val sign = if (diff > 0.0) "+" else ""
                                Text(
                                    if (diff == 0.0) "Selisih: 0 (Sesuai sistem)"
                                    else "Selisih Penyesuaian: $sign${AgroFormatters.formatNumber(diff)} ${selected.unit}",
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = diffColor,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showReasonSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text("Alasan: ", fontSize = 12.sp, color = AgroSlate500)
                            Text(reason, fontWeight = FontWeight.Bold, color = AgroSlate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                    }

                    // Quick Note chips (mirrors TransaksiScreen)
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
                        label = { Text("Keterangan / Catatan Tambahan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val (saveSrc, saveMod) = rememberSpringPress()
                    Button(
                        enabled = selected != null && actualVal != null && diff != 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                        shape = RoundedCornerShape(14.dp),
                        interactionSource = saveSrc,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(saveMod),
                        onClick = { showConfirm = true }
                    ) {
                        Text(
                            "Simpan Penyesuaian Stok Fisik",
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Opname History Header Card (matches TransaksiScreen history header + CSV export)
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
                        Text(
                            "Riwayat Opname (${opnameHistory.size})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AgroSlate900
                        )
                        OutlinedButton(
                            onClick = {
                                val rows = listOf(
                                    listOf("Tanggal", "SKU", "Nama Barang", "Selisih", "Satuan", "Stok Awal", "Stok Akhir", "Keterangan")
                                ) + opnameHistory.map {
                                    listOf(
                                        AgroFormatters.formatDateTime(it.timestamp),
                                        it.productSku,
                                        it.productName,
                                        it.qty,
                                        it.unit,
                                        it.prevStock,
                                        it.newStock,
                                        it.note
                                    )
                                }
                                val csv = AgroCsv.build(rows)
                                NativeShareHelper.shareTextFile(
                                    context,
                                    "riwayat-opname-agro.csv",
                                    csv,
                                    "text/csv",
                                    "Bagikan Riwayat Opname CSV"
                                )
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
                        listOf("SEMUA" to "Semua", "LEBIH" to "Lebih (+)", "KURANG" to "Kurang (-)").forEach { (key, lbl) ->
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

        if (opnameHistory.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AgroOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Belum ada riwayat penyesuaian opname yang cocok.",
                        fontSize = 13.sp,
                        color = AgroSlate500,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(opnameHistory, key = { it.id }) { trx ->
                val isPlus = trx.qty >= 0.0
                val color = if (isPlus) AgroEmerald else AgroRed
                val bg = if (isPlus) AgroEmeraldBg else AgroRedBg
                val border = if (isPlus) AgroEmeraldBorder else AgroRedBorder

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
                                if (isPlus) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                trx.productName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${trx.productSku} · ${AgroFormatters.formatDateTime(trx.timestamp)}",
                                fontSize = 11.sp,
                                color = AgroSlate500
                            )
                            if (trx.note.isNotBlank()) {
                                Text(
                                    trx.note,
                                    fontSize = 11.sp,
                                    color = AgroSlate700,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val sign = if (trx.qty > 0) "+" else ""
                            Surface(
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                shape = RoundedCornerShape(8.dp)
                            ) {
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
    }

    if (showProductSheet) {
        OptionPickerSheet(
            title = "Pilih Barang untuk Opname",
            options = products.sortedBy { it.name.lowercase() }.map { p ->
                val st = AgroFormatters.getStockStatus(p)
                PickerOption(
                    value = p.id,
                    label = p.name,
                    sku = p.sku,
                    subtitle = "Sistem: ${AgroFormatters.formatNumber(p.stock)} ${p.unit}",
                    statusColor = when (st) {
                        StockStatus.HABIS -> AgroRed
                        StockStatus.MENIPIS -> AgroAmber
                        StockStatus.AMAN -> AgroEmerald
                    }
                )
            },
            selectedValue = selectedId,
            onSelect = { selectedId = it },
            onDismiss = { showProductSheet = false }
        )
    }

    if (showReasonSheet) {
        OptionPickerSheet(
            title = "Pilih Alasan Penyesuaian",
            searchable = false,
            options = reasons.map { PickerOption(it, it) },
            selectedValue = reason,
            onSelect = { reason = it },
            onDismiss = { showReasonSheet = false }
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
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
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

    if (showConfirm && selected != null && actualVal != null) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Konfirmasi Stok Opname", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "Stok sistem \"${selected.name}\" akan diubah dari ${AgroFormatters.formatNumber(selected.stock)} menjadi ${AgroFormatters.formatNumber(actualVal.coerceAtLeast(0.0))} ${selected.unit} ($reason)."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                    onClick = {
                        showConfirm = false
                        onSubmitOpname(selected.id, actualVal, reason, note, selectedTimestamp) {
                            note = ""
                            selectedTimestamp = System.currentTimeMillis()
                        }
                    }
                ) {
                    Text("Ya, Sesuaikan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Batal") }
            }
        )
    }
}
