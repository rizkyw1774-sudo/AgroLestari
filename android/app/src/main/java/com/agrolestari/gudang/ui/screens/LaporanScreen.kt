package com.agrolestari.gudang.ui.screens

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.agrolestari.gudang.data.model.AutoSnapshotEntity
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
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
import com.agrolestari.gudang.util.AgroBackupSerializer
import com.agrolestari.gudang.util.AgroCsv
import com.agrolestari.gudang.util.AgroFormatters
import com.agrolestari.gudang.util.NativeShareHelper
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

@Composable
fun LaporanScreen(
    products: List<ProductEntity>,
    transactions: List<StockTransactionEntity>,
    reminders: List<SyncReminderEntity>,
    snapshots: List<AutoSnapshotEntity>,
    autoBackupOn: Boolean,
    lastBackupTs: Long,
    onToggleAutoBackup: (Boolean) -> Unit,
    onCreateSnapshotNow: () -> Unit,
    onRestoreSnapshotJson: (String) -> Unit,
    onMarkManualBackup: () -> Unit,
    onResetFactory: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var valSearch by remember { mutableStateOf("") }
    var valCategory by remember { mutableStateOf("SEMUA") }
    var valSortMode by remember { mutableStateOf("ASET") }
    var expandedProdId by remember { mutableStateOf<String?>(null) }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val json = AgroBackupSerializer.toJson(products, transactions, reminders)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            onMarkManualBackup()
            onToast("Cadangan JSON berhasil disimpan")
        } catch (_: Exception) {
            onToast("Gagal menyimpan file JSON")
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
        if (AgroBackupSerializer.parseJson(text) == null) {
            onToast("Format file JSON cadangan tidak valid")
        } else {
            pendingRestoreJson = text
        }
    }

    val exportCard: @Composable (Modifier) -> Unit = { cardModifier ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, AgroOutline),
            modifier = cardModifier
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Ekspor & Bagikan Laporan", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                Text("Kirim laporan stok Excel CSV atau dokumen PDF langsung lewat WhatsApp/Email.", fontSize = 12.sp, color = AgroSlate500)

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        val rows = listOf(
                            listOf("SKU", "Nama Barang", "Kategori", "Satuan", "Stok", "Stok Min", "Harga Modal", "Harga Jual", "Nilai Aset", "Lokasi")
                        ) + products.sortedBy { it.sku }.map { p ->
                            val valAset = (max(0.0, p.stock) * p.cost).roundToLong()
                            listOf(p.sku, p.name, p.category, p.unit, p.stock, p.minStock, p.cost, p.price, valAset, p.location)
                        }
                        val csv = AgroCsv.build(rows)
                        NativeShareHelper.shareTextFile(context, "laporan-stok-agrolestari.csv", csv, "text/csv", "Bagikan Laporan Stok CSV")
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bagikan Data Stok CSV (${products.size} barang)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        val rows = listOf(
                            listOf("Tanggal", "SKU", "Nama Barang", "Tipe", "Jumlah", "Satuan", "Stok Awal", "Stok Akhir", "Keterangan")
                        ) + transactions.map { t ->
                            listOf(
                                AgroFormatters.formatDateTime(t.timestamp),
                                t.productSku,
                                t.productName,
                                t.type,
                                t.qty,
                                t.unit,
                                t.prevStock,
                                t.newStock,
                                t.note
                            )
                        }
                        val csv = AgroCsv.build(rows)
                        NativeShareHelper.shareTextFile(context, "riwayat-mutasi-agrolestari.csv", csv, "text/csv", "Bagikan Riwayat Mutasi CSV")
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bagikan Riwayat Mutasi CSV (${transactions.size})", fontWeight = FontWeight.Bold)
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        shareNativePdfReport(context, products)
                        onToast("Dokumen PDF dibuat")
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ekspor & Bagikan Laporan PDF", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    val backupCard: @Composable (Modifier) -> Unit = { cardModifier ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, AgroOutline),
            modifier = cardModifier
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Cadangan Data & Pemulihan (SQLite Lokal)", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                if (lastBackupTs > 0L) {
                    Surface(color = AgroEmeraldBg, border = BorderStroke(1.dp, AgroEmeraldBorder), shape = RoundedCornerShape(10.dp)) {
                        Text(
                            "Ekspor cadangan terakhir: ${AgroFormatters.formatDateTime(lastBackupTs)}",
                            fontSize = 12.sp,
                            color = AgroPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                            saveJsonLauncher.launch("agro-lestari-backup-$stamp.json")
                        }
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan JSON", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        onClick = { openJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pulihkan JSON", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, AgroOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cadangan Otomatis (Tiap 4 Hari)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Menyimpan 3 salinan terbaru otomatis di database perangkat.", fontSize = 11.sp, color = AgroSlate500)
                        }
                        Switch(
                            checked = autoBackupOn,
                            onCheckedChange = onToggleAutoBackup,
                            colors = SwitchDefaults.colors(checkedTrackColor = AgroPrimary)
                        )
                    }
                }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    onClick = onCreateSnapshotNow
                ) {
                    Text("Buat Titik Cadangan Sekarang", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isWide) 20.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 14.dp)
        ) {
            if (isWide) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        exportCard(Modifier.weight(1f).fillMaxHeight())
                        backupCard(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            } else {
                item { exportCard(Modifier.fillMaxWidth()) }
                item { backupCard(Modifier.fillMaxWidth()) }
            }

            if (snapshots.isNotEmpty()) {
                item {
                    Text("Riwayat Cadangan Lokal (${snapshots.size})", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                }
                if (isWide) {
                    val snapRows = snapshots.chunked(2)
                    items(snapRows, key = { pair -> pair.joinToString("-") { it.ts.toString() } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { snap ->
                                val kindLabel = when (snap.kind) {
                                    "auto" -> "Otomatis"
                                    "safety" -> "Pengaman"
                                    else -> "Manual"
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, AgroOutline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("$kindLabel · ${AgroFormatters.formatDateTime(snap.ts)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("${snap.productCount} barang · ${snap.transactionCount} mutasi", fontSize = 11.sp, color = AgroSlate500)
                                        }
                                        TextButton(onClick = { pendingRestoreJson = snap.json }) {
                                            Text("Pulihkan", color = AgroPrimary, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(snapshots, key = { it.ts }) { snap ->
                        val kindLabel = when (snap.kind) {
                            "auto" -> "Otomatis"
                            "safety" -> "Pengaman"
                            else -> "Manual"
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
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$kindLabel · ${AgroFormatters.formatDateTime(snap.ts)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${snap.productCount} barang · ${snap.transactionCount} mutasi", fontSize = 11.sp, color = AgroSlate500)
                                }
                                TextButton(onClick = { pendingRestoreJson = snap.json }) {
                                    Text("Pulihkan", color = AgroPrimary, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

        // Interactive Soft-Divided Valuation Table
        item {
            val categories = remember(products) {
                products.map { it.category.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
            }
            val filteredVal = remember(products, valSearch, valCategory, valSortMode) {
                val q = valSearch.trim().lowercase()
                val base = products.filter { p ->
                    val matchQ = q.isEmpty() ||
                        p.name.lowercase().contains(q) ||
                        p.sku.lowercase().contains(q) ||
                        p.category.lowercase().contains(q) ||
                        p.location.lowercase().contains(q)
                    val matchC = valCategory == "SEMUA" || p.category.equals(valCategory, ignoreCase = true)
                    matchQ && matchC
                }
                when (valSortMode) {
                    "NAMA" -> base.sortedBy { it.name.lowercase() }
                    "STOK" -> base.sortedBy { it.stock }
                    "LABA" -> base.sortedByDescending { (max(0.0, it.stock) * (it.price - it.cost)).roundToLong() }
                    else -> base.sortedByDescending { (max(0.0, it.stock) * it.cost).roundToLong() }
                }
            }
            val totalFilteredCost = remember(filteredVal) {
                filteredVal.sumOf { (max(0.0, it.stock) * it.cost).roundToLong() }
            }
            val totalFilteredSell = remember(filteredVal) {
                filteredVal.sumOf { (max(0.0, it.stock) * it.price).roundToLong() }
            }
            val softDividerColor = AgroOutline.copy(alpha = 0.65f)

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Laporan Valuasi & Stok Gudang", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                    Text(
                        "Menampilkan ${filteredVal.size} dari ${products.size} barang · Ketuk baris untuk rincian stok & margin",
                        fontSize = 11.sp,
                        color = AgroSlate500
                    )

                    OutlinedTextField(
                        value = valSearch,
                        onValueChange = { valSearch = it },
                        placeholder = { Text("Cari nama barang, SKU, atau rak…", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (valSearch.isNotEmpty()) {
                                IconButton(onClick = { valSearch = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Bersihkan")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category Filter Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = valCategory == "SEMUA",
                                onClick = { valCategory = "SEMUA" },
                                label = { Text("Semua (${products.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AgroPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        items(categories) { cat ->
                            val selected = valCategory.equals(cat, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { valCategory = if (selected) "SEMUA" else cat },
                                label = { Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AgroPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    // Interactive Sort Mode Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val sorts = listOf(
                            "ASET" to "Modal Tertinggi",
                            "LABA" to "Laba Tertinggi",
                            "STOK" to "Stok Terendah",
                            "NAMA" to "Nama A-Z"
                        )
                        items(sorts) { (code, label) ->
                            val active = valSortMode == code
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) AgroEmeraldBg else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (active) AgroPrimary else softDividerColor),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { valSortMode = code }
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (active) AgroPrimary else AgroSlate700,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, softDividerColor),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            // Soft Divided Table Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .background(Color(0xFFF8FAFC)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "SKU & Barang",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate700,
                                    modifier = Modifier.weight(1.75f).padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                                VerticalDivider(color = softDividerColor, modifier = Modifier.fillMaxHeight())
                                Text(
                                    "Stok",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate700,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.85f).padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                                VerticalDivider(color = softDividerColor, modifier = Modifier.fillMaxHeight())
                                Text(
                                    "Nilai Modal",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate700,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.2f).padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                            HorizontalDivider(color = softDividerColor)

                            if (filteredVal.isEmpty()) {
                                Text(
                                    "Tidak ada barang yang cocok dengan filter ini.",
                                    fontSize = 12.sp,
                                    color = AgroSlate500,
                                    modifier = Modifier.padding(18.dp)
                                )
                            } else {
                                filteredVal.forEachIndexed { idx, p ->
                                    val value = (max(0.0, p.stock) * p.cost).roundToLong()
                                    val sellVal = (max(0.0, p.stock) * p.price).roundToLong()
                                    val estProfit = sellVal - value
                                    val isExp = expandedProdId == p.id
                                    val arrowRot by animateFloatAsState(
                                        targetValue = if (isExp) 90f else 0f,
                                        label = "expand_arrow"
                                    )
                                    val healthRatio = (p.stock / max(1.0, p.minStock * 2.5)).toFloat().coerceIn(0f, 1f)
                                    val marginPct = if (p.cost > 0L) (((p.price - p.cost).toDouble() / p.cost) * 100.0).roundToLong() else 0L

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .background(if (isExp) AgroEmeraldBg.copy(alpha = 0.65f) else if (idx % 2 == 1) Color(0xFFFAFBFD) else Color.White)
                                            .clickable { expandedProdId = if (isExp) null else p.id },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1.75f).padding(horizontal = 8.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = if (isExp) AgroPrimary else AgroSlate500,
                                                modifier = Modifier.size(16.dp).rotate(arrowRot)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Column {
                                                Text(p.sku, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                                                Text(p.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate900, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        VerticalDivider(color = softDividerColor, modifier = Modifier.fillMaxHeight())
                                        Text(
                                            "${AgroFormatters.formatNumber(p.stock)} ${p.unit}",
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (p.stock <= 0.0) AgroRed else AgroSlate900,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.85f).padding(horizontal = 8.dp, vertical = 9.dp)
                                        )
                                        VerticalDivider(color = softDividerColor, modifier = Modifier.fillMaxHeight())
                                        Text(
                                            AgroFormatters.formatRupiah(value),
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = AgroEmerald,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1.2f).padding(horizontal = 10.dp, vertical = 9.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = isExp) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(AgroEmeraldBg.copy(alpha = 0.5f))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "Modal: ${AgroFormatters.formatRupiah(p.cost)} · Jual: ${AgroFormatters.formatRupiah(p.price)}",
                                                    fontSize = 11.sp,
                                                    color = AgroSlate700
                                                )
                                                Text(
                                                    "Margin +$marginPct%",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = AgroPrimary
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "Potensi Omset: ${AgroFormatters.formatRupiah(sellVal)}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AgroSlate700
                                                )
                                                Text(
                                                    "Laba: ${AgroFormatters.formatRupiah(estProfit)}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (estProfit < 0L) AgroRed else AgroEmerald
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { healthRatio },
                                                color = if (p.stock <= 0.0) AgroRed else AgroPrimary,
                                                trackColor = Color.White,
                                                strokeCap = StrokeCap.Round,
                                                modifier = Modifier.fillMaxWidth().height(6.dp)
                                            )
                                            Text(
                                                "Kesehatan stok: ${AgroFormatters.formatNumber(p.stock)} / Min ${AgroFormatters.formatNumber(p.minStock)} ${p.unit} · Rak: ${p.location.ifBlank { "-" }}",
                                                fontSize = 10.sp,
                                                color = AgroSlate500
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = softDividerColor)
                                }

                                // Soft Total Summary Footer Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .background(AgroEmeraldBg),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "TOTAL (${filteredVal.size} ITEM)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AgroPrimary,
                                        modifier = Modifier.weight(2.6f).padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                    VerticalDivider(color = AgroEmeraldBorder, modifier = Modifier.fillMaxHeight())
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        modifier = Modifier.weight(1.2f).padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            AgroFormatters.formatRupiah(totalFilteredCost),
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = AgroSlate900
                                        )
                                        Text(
                                            "Omset ${AgroFormatters.formatRupiah(totalFilteredSell)}",
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AgroPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Factory Reset Danger Zone
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AgroRedBg,
                border = BorderStroke(1.dp, AgroRedBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AgroRed, modifier = Modifier.size(18.dp))
                        Text("Reset Data Bawaan", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = AgroRed)
                    }
                    Text(
                        "Mengembalikan seluruh barang dan riwayat ke contoh awal Agro Lestari (cadangan pengaman dibuat otomatis sebelum reset).",
                        fontSize = 12.sp,
                        color = AgroSlate700
                    )
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AgroRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset ke Data Awal", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    }

    if (pendingRestoreJson != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Pulihkan Data Cadangan?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Data saat ini akan diganti dengan isi cadangan. Salinan pengaman dari data saat ini akan otomatis disimpan terlebih dahulu.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                    onClick = {
                        val json = pendingRestoreJson ?: return@Button
                        pendingRestoreJson = null
                        onRestoreSnapshotJson(json)
                    }
                ) {
                    Text("Ya, Pulihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) { Text("Batal") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Semua Data?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Semua barang dan catatan mutasi saat ini akan dikembalikan ke data awal bawaan aplikasi.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AgroRed),
                    onClick = {
                        showResetConfirm = false
                        onResetFactory()
                    }
                ) {
                    Text("Ya, Reset Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Batal") }
            }
        )
    }
}

private fun shareNativePdfReport(context: android.content.Context, products: List<ProductEntity>) {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 36f

    val titlePaint = Paint().apply {
        color = AndroidColor.rgb(20, 83, 45)
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint().apply {
        color = AndroidColor.rgb(100, 116, 139)
        textSize = 10f
    }
    val headerPaint = Paint().apply {
        color = AndroidColor.rgb(15, 23, 42)
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint().apply {
        color = AndroidColor.rgb(30, 41, 59)
        textSize = 9.5f
    }
    val linePaint = Paint().apply {
        color = AndroidColor.rgb(226, 232, 240)
        strokeWidth = 1f
    }

    val sorted = products.sortedBy { it.sku }
    val totalVal = sorted.sumOf { (max(0.0, it.stock) * it.cost).roundToLong() }
    val totalRev = sorted.sumOf { (max(0.0, it.stock) * it.price).roundToLong() }

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
    var canvas = page.canvas
    var y = 48f

    canvas.drawText("LAPORAN STOK GUDANG AGRO LESTARI", margin, y, titlePaint)
    y += 16f
    canvas.drawText(
        "Dicetak: ${AgroFormatters.formatDateTime(System.currentTimeMillis())} · Total SKU: ${sorted.size} · Nilai Aset: ${AgroFormatters.formatRupiah(totalVal)} · Omset: ${AgroFormatters.formatRupiah(totalRev)}",
        margin,
        y,
        subtitlePaint
    )
    y += 18f

    fun drawTableHeader() {
        canvas.drawText("SKU", margin, y, headerPaint)
        canvas.drawText("Nama Barang", margin + 62f, y, headerPaint)
        canvas.drawText("Stok", margin + 305f, y, headerPaint)
        canvas.drawText("Modal", margin + 375f, y, headerPaint)
        canvas.drawText("Nilai Aset", margin + 455f, y, headerPaint)
        y += 6f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 14f
    }

    drawTableHeader()

    for (p in sorted) {
        if (y > pageHeight - 50f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = 48f
            drawTableHeader()
        }
        val assetValue = (max(0.0, p.stock) * p.cost).roundToLong()
        val shortName = if (p.name.length > 38) p.name.take(37) + "…" else p.name
        canvas.drawText(p.sku, margin, y, bodyPaint)
        canvas.drawText(shortName, margin + 62f, y, bodyPaint)
        canvas.drawText("${AgroFormatters.formatNumber(p.stock)} ${p.unit}", margin + 305f, y, bodyPaint)
        canvas.drawText(AgroFormatters.formatRupiah(p.cost), margin + 375f, y, bodyPaint)
        canvas.drawText(AgroFormatters.formatRupiah(assetValue), margin + 455f, y, bodyPaint)
        y += 16f
    }

    doc.finishPage(page)

    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(dir, "laporan-stok-agro-lestari.pdf")
    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Laporan Stok Gudang Agro Lestari")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan Laporan PDF"))
}
