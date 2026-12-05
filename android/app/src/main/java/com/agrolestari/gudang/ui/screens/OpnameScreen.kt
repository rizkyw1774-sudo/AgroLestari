package com.agrolestari.gudang.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import kotlin.math.max
import kotlin.math.roundToLong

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

    var selectedProductId by remember { mutableStateOf("") }
    var actualStockText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("Stok Fisik Rutin") }
    var note by remember { mutableStateOf("") }
    var timestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var searchHistory by remember { mutableStateOf("") }
    var diffFilter by remember { mutableStateOf("SEMUA") }
    var rangeStart by remember { mutableStateOf<Long?>(null) }
    var rangeEnd by remember { mutableStateOf<Long?>(null) }

    var showProductPicker by remember { mutableStateOf(false) }
    var showReasonPicker by remember { mutableStateOf(false) }
    var showDiffPicker by remember { mutableStateOf(false) }
    var showDateTimePicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    LaunchedEffect(products) {
        if (selectedProductId.isBlank() && products.isNotEmpty()) {
            selectedProductId = products.first().id
            actualStockText = AgroFormatters.formatNumber(products.first().stock).replace(".", "").replace(",", ".")
        }
    }

    val selectedProduct = remember(products, selectedProductId) {
        products.firstOrNull { it.id == selectedProductId } ?: products.firstOrNull()
    }

    val parsedActual = actualStockText.replace(",", ".").toDoubleOrNull()
    val diff = if (selectedProduct != null && parsedActual != null) {
        ((parsedActual - selectedProduct.stock) * 1000.0).roundToLong() / 1000.0
    } else 0.0

    val opnameHistory = remember(transactions) {
        transactions.filter { it.type == "OPNAME" }
    }

    val txDayKeys = remember(opnameHistory) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        opnameHistory.map { fmt.format(Date(it.timestamp)) }.toSet()
    }

    val filteredHistory = remember(opnameHistory, searchHistory, diffFilter, rangeStart, rangeEnd) {
        val q = searchHistory.trim().lowercase()
        opnameHistory.filter { trx ->
            val matchDiff = when (diffFilter) {
                "LEBIH" -> trx.qty > 0.0
                "KURANG" -> trx.qty < 0.0
                else -> true
            }
            val matchSearch = q.isEmpty() ||
                trx.productName.lowercase().contains(q) ||
                trx.productSku.lowercase().contains(q) ||
                trx.note.lowercase().contains(q)
            val matchStart = rangeStart == null || trx.timestamp >= rangeStart!!
            val matchEnd = rangeEnd == null || trx.timestamp <= rangeEnd!!
            matchDiff && matchSearch && matchStart && matchEnd
        }
    }

    fun exportOpnameCsv(chooserTitle: String) {
        val rows = mutableListOf<List<Any?>>(
            listOf("Waktu", "SKU", "Nama Barang", "Selisih", "Satuan", "Stok Sistem", "Stok Fisik", "Keterangan")
        )
        filteredHistory.forEach { t ->
            rows.add(
                listOf(
                    AgroFormatters.formatDateTime(t.timestamp),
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
            filename = "riwayat-opname-agro-lestari.csv",
            content = AgroCsv.build(rows),
            mimeType = "text/csv",
            chooserTitle = chooserTitle
        )
    }

    val reasons = remember {
        listOf(
            "Stok Fisik Rutin",
            "Barang Rusak / Pecah",
            "Kadaluarsa",
            "Selisih Hitung",
            "Hilang / Susut"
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
                                    "Catat Cek Fisik (Opname)",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                                Text(
                                    "Samakan stok sistem dengan jumlah fisik nyata di rak gudang.",
                                    fontSize = 12.5.sp,
                                    color = AgroSlate500
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AgroAmberBg,
                                border = BorderStroke(1.dp, AgroAmberBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFFEF3C7)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.FactCheck, contentDescription = null, tint = AgroAmber, modifier = Modifier.size(17.dp))
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "Mode Penyesuaian Stok Nyata",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF78350F)
                                        )
                                        Text(
                                            "Selisih otomatis tercatat di buku mutasi & riwayat opname.",
                                            fontSize = 11.sp,
                                            color = Color(0xFF92400E)
                                        )
                                    }
                                }
                            }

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
                                                "Stok di catatan sistem: ${selectedProduct.sku}",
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
                                    Text("Jumlah Fisik Nyata *", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                    OutlinedTextField(
                                        value = actualStockText,
                                        onValueChange = { actualStockText = it },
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

                            if (selectedProduct != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val cur = actualStockText.replace(",", ".").toDoubleOrNull() ?: selectedProduct.stock
                                            val next = max(0.0, cur - 1.0)
                                            actualStockText = AgroFormatters.formatNumber(next).replace(".", "").replace(",", ".")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("-1 ${selectedProduct.unit}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            actualStockText = AgroFormatters.formatNumber(selectedProduct.stock).replace(".", "").replace(",", ".")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val cur = actualStockText.replace(",", ".").toDoubleOrNull() ?: selectedProduct.stock
                                            val next = cur + 1.0
                                            actualStockText = AgroFormatters.formatNumber(next).replace(".", "").replace(",", ".")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+1 ${selectedProduct.unit}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            AnimatedVisibility(visible = selectedProduct != null && parsedActual != null) {
                                val bg = when {
                                    diff > 0.0 -> AgroEmeraldBg
                                    diff < 0.0 -> AgroRedBg
                                    else -> Color(0xFFF1F5F9)
                                }
                                val border = when {
                                    diff > 0.0 -> AgroEmeraldBorder
                                    diff < 0.0 -> AgroRedBorder
                                    else -> AgroOutline
                                }
                                val fg = when {
                                    diff > 0.0 -> AgroEmerald
                                    diff < 0.0 -> AgroRed
                                    else -> AgroSlate700
                                }
                                val label = when {
                                    diff > 0.0 -> "Selisih Lebih: +${AgroFormatters.formatNumber(diff)} ${selectedProduct?.unit ?: ""}"
                                    diff < 0.0 -> "Selisih Kurang: ${AgroFormatters.formatNumber(diff)} ${selectedProduct?.unit ?: ""}"
                                    else -> "Stok Fisik Sama dengan Sistem (Selisih 0)"
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        label,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Alasan Penyesuaian", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, AgroOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showReasonPicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(reason, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroSlate900)
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = AgroSlate500)
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    label = { Text("Catatan Tambahan") },
                                    placeholder = { Text("Mis: Kemasan sobek di rak B...", fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Audit Mingguan", "Rak Depan", "Kemasan Rusak").forEach { qn ->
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

                            val (subSrc, subMod) = rememberSpringPress()
                            Button(
                                enabled = selectedProduct != null && parsedActual != null,
                                onClick = {
                                    val pid = selectedProduct?.id ?: return@Button
                                    val act = parsedActual ?: return@Button
                                    onSubmitOpname(pid, act, reason, note, timestamp) {
                                        note = ""
                                        timestamp = System.currentTimeMillis()
                                    }
                                },
                                interactionSource = subSrc,
                                modifier = subMod.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary)
                            ) {
                                Text("Simpan Penyesuaian Opname", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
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
                                        "Buku Riwayat Opname Stok",
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AgroSlate900
                                    )
                                    Text(
                                        "${filteredHistory.size} dari ${opnameHistory.size} catatan opname",
                                        fontSize = 12.sp,
                                        color = AgroSlate500
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { exportOpnameCsv("Bagikan Riwayat Opname") },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Bagikan", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { exportOpnameCsv("Simpan Riwayat Opname CSV") },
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

                            OutlinedTextField(
                                value = searchHistory,
                                onValueChange = { searchHistory = it },
                                placeholder = { Text("Cari barang / SKU / catatan opname…", fontSize = 12.5.sp) },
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
                                modifier = Modifier.fillMaxWidth()
                            )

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
                                        .clickable { showDiffPicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            when (diffFilter) {
                                                "LEBIH" -> "Selisih Lebih (+)"
                                                "KURANG" -> "Selisih Kurang (-)"
                                                else -> "Semua Selisih"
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

                                if (searchHistory.isNotEmpty() || diffFilter != "SEMUA" || rangeStart != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AgroRedBg,
                                        border = BorderStroke(1.dp, AgroRedBorder),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                searchHistory = ""
                                                diffFilter = "SEMUA"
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
                                    "Belum ada riwayat penyesuaian opname.",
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
                                            Text("WAKTU & ALASAN", modifier = Modifier.weight(1.7f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500)
                                            Text("BARANG", modifier = Modifier.weight(1.5f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500)
                                            Text("SELISIH", modifier = Modifier.weight(0.95f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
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
                                    filteredHistory.take(80).forEach { trx ->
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
            title = "Pilih Barang Opname",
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
                    subtitle = "Stok sistem: ${AgroFormatters.formatNumber(p.stock)} ${p.unit} · ${p.category}",
                    statusColor = color
                )
            },
            selectedValue = selectedProduct?.id ?: "",
            onSelect = { pid ->
                selectedProductId = pid
                products.firstOrNull { it.id == pid }?.let { prod ->
                    actualStockText = AgroFormatters.formatNumber(prod.stock).replace(".", "").replace(",", ".")
                }
            },
            onDismiss = { showProductPicker = false }
        )
    }

    if (showReasonPicker) {
        OptionPickerSheet(
            title = "Alasan Penyesuaian",
            options = reasons.map { PickerOption(it, it) },
            selectedValue = reason,
            searchable = false,
            onSelect = { reason = it },
            onDismiss = { showReasonPicker = false }
        )
    }

    if (showDiffPicker) {
        OptionPickerSheet(
            title = "Filter Selisih Opname",
            options = listOf(
                PickerOption("SEMUA", "Semua Selisih"),
                PickerOption("LEBIH", "Selisih Lebih (+)"),
                PickerOption("KURANG", "Selisih Kurang (-)")
            ),
            selectedValue = diffFilter,
            searchable = false,
            onSelect = { diffFilter = it },
            onDismiss = { showDiffPicker = false }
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
