package com.agrolestari.gudang.ui.screens

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.agrolestari.gudang.data.model.AutoSnapshotEntity
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
import com.agrolestari.gudang.ui.components.AnimatedProgressGauge
import com.agrolestari.gudang.ui.components.AnimatedSlidingPillTabs
import com.agrolestari.gudang.ui.components.AnimatedToggleSwitch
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
import com.agrolestari.gudang.util.AgroBackupSerializer
import com.agrolestari.gudang.util.AgroCsv
import com.agrolestari.gudang.util.AgroFormatters
import com.agrolestari.gudang.util.NativeShareHelper
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToLong

private enum class ValuationSort {
    MODAL_DESC, OMSET_DESC, LABA_DESC, NAME_ASC
}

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
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("SEMUA") }
    var selectedStatus by remember { mutableStateOf("SEMUA") }
    var viewModeIdx by remember { mutableIntStateOf(0) } // 0 = Tabel, 1 = Kartu
    var sortMode by remember { mutableStateOf(ValuationSort.MODAL_DESC) }
    var expandedRowId by remember { mutableStateOf<String?>(null) }
    var showStorageAccordion by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val jsonPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    onRestoreSnapshotJson(text)
                } else {
                    onToast("File cadangan kosong")
                }
            } catch (_: Exception) {
                onToast("Gagal membaca file backup")
            }
        }
    }

    val categories = remember(products) {
        products.map { it.category }.distinct().sorted()
    }

    val needRestockCount = remember(products) {
        products.count { it.stock <= it.minStock }
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory, selectedStatus, sortMode) {
        val q = searchQuery.trim().lowercase()
        val list = products.filter { p ->
            val st = AgroFormatters.getStockStatus(p)
            val matchSearch = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            val matchCat = selectedCategory == "SEMUA" || p.category == selectedCategory
            val matchStatus = when (selectedStatus) {
                "RESTOK" -> p.stock <= p.minStock
                "AMAN" -> st == StockStatus.AMAN
                "MENIPIS" -> st == StockStatus.MENIPIS
                "HABIS" -> st == StockStatus.HABIS
                else -> true
            }
            matchSearch && matchCat && matchStatus
        }
        when (sortMode) {
            ValuationSort.MODAL_DESC -> list.sortedByDescending { (max(0.0, it.stock) * it.cost).roundToLong() }
            ValuationSort.OMSET_DESC -> list.sortedByDescending { (max(0.0, it.stock) * it.price).roundToLong() }
            ValuationSort.LABA_DESC -> list.sortedByDescending { (max(0.0, it.stock) * (it.price - it.cost)).roundToLong() }
            ValuationSort.NAME_ASC -> list.sortedBy { it.name.lowercase() }
        }
    }

    val totalModal = remember(filteredProducts) {
        filteredProducts.sumOf { (max(0.0, it.stock) * it.cost).roundToLong() }
    }
    val totalOmset = remember(filteredProducts) {
        filteredProducts.sumOf { (max(0.0, it.stock) * it.price).roundToLong() }
    }
    val totalLaba = totalOmset - totalModal
    val marginPct = if (totalOmset > 0L) ((totalLaba.toDouble() / totalOmset) * 100.0).roundToLong() else 0L

    fun exportStockCsv() {
        val rows = mutableListOf<List<Any?>>(
            listOf("SKU", "Nama Barang", "Kategori", "Satuan", "Stok", "Stok Minimum", "Harga Modal", "Harga Jual", "Nilai Modal", "Potensi Omset", "Status", "Lokasi")
        )
        products.sortedBy { it.sku }.forEach { p ->
            val m = (max(0.0, p.stock) * p.cost).roundToLong()
            val o = (max(0.0, p.stock) * p.price).roundToLong()
            rows.add(
                listOf(
                    p.sku,
                    p.name,
                    p.category,
                    p.unit,
                    p.stock,
                    p.minStock,
                    p.cost,
                    p.price,
                    m,
                    o,
                    AgroFormatters.stockStatusLabel(p),
                    p.location
                )
            )
        }
        NativeShareHelper.shareTextFile(
            context = context,
            filename = "laporan-stok-agro-lestari.csv",
            content = AgroCsv.build(rows),
            mimeType = "text/csv",
            chooserTitle = "Ekspor Laporan Stok Excel (CSV)"
        )
        onToast("Laporan Stok CSV siap dibagikan")
    }

    fun exportTransactionsCsv(onlyOpname: Boolean) {
        val list = if (onlyOpname) transactions.filter { it.type == "OPNAME" } else transactions
        val rows = mutableListOf<List<Any?>>(
            listOf("Waktu", "Tipe", "SKU", "Nama Barang", "Mutasi", "Satuan", "Stok Awal", "Stok Akhir", "Keterangan")
        )
        list.forEach { t ->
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
            filename = if (onlyOpname) "laporan-opname-agro-lestari.csv" else "riwayat-mutasi-agro-lestari.csv",
            content = AgroCsv.build(rows),
            mimeType = "text/csv",
            chooserTitle = if (onlyOpname) "Ekspor Laporan Opname CSV" else "Ekspor Riwayat Mutasi CSV"
        )
        onToast("File CSV siap dibagikan")
    }

    fun exportBackupJson() {
        val json = AgroBackupSerializer.toJson(products, transactions, reminders)
        NativeShareHelper.shareTextFile(
            context = context,
            filename = "backup-agro-lestari.json",
            content = json,
            mimeType = "application/json",
            chooserTitle = "Simpan Backup JSON Agro Lestari"
        )
        onMarkManualBackup()
        onToast("File Backup JSON dibuat")
    }

    val chevronRot by animateFloatAsState(
        targetValue = if (showStorageAccordion) 180f else 0f,
        animationSpec = tween(220),
        label = "storageChevron"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth
        val splitTopCards = widthDp >= 740.dp
        val isWideScreen = widthDp >= 640.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (isWideScreen) 20.dp else 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val exportCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AgroOutline),
                        modifier = cardMod.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFD1FAE5)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.TableChart, contentDescription = null, tint = AgroPrimary, modifier = Modifier.size(21.dp))
                                    }
                                    Column {
                                        Text("Ekspor & Cetak Laporan", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                                        Text(
                                            "Unduh Excel CSV, bagikan stok, atau cetak laporan PDF siap arsip.",
                                            fontSize = 12.sp,
                                            color = AgroSlate500
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val (csvSrc, csvMod) = rememberSpringPress()
                                    Button(
                                        onClick = { exportStockCsv() },
                                        interactionSource = csvSrc,
                                        modifier = csvMod.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Data Stok (CSV)", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    val (mutSrc, mutMod) = rememberSpringPress()
                                    OutlinedButton(
                                        onClick = { exportTransactionsCsv(onlyOpname = false) },
                                        interactionSource = mutSrc,
                                        modifier = mutMod.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = AgroEmeraldBg),
                                        border = BorderStroke(1.dp, AgroEmeraldBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, tint = AgroPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Riwayat Mutasi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val (shSrc, shMod) = rememberSpringPress()
                                    Button(
                                        onClick = { exportStockCsv() },
                                        interactionSource = shSrc,
                                        modifier = shMod.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFF1F5F9),
                                            contentColor = AgroSlate900
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Bagikan Stok", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    val (pdfSrc, pdfMod) = rememberSpringPress()
                                    Button(
                                        onClick = {
                                            shareNativePdfReport(context, products)
                                            onToast("Laporan PDF siap dicetak atau dibagikan")
                                        },
                                        interactionSource = pdfSrc,
                                        modifier = pdfMod.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AgroSlate900),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Cetak / Simpan PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = Color(0xFFF1F5F9))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Laporan Opname (CSV)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AgroPrimary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { exportTransactionsCsv(onlyOpname = true) }
                                            .padding(horizontal = 4.dp, vertical = 3.dp)
                                    )
                                    Text(
                                        "Format Excel & PDF",
                                        fontSize = 11.5.sp,
                                        color = AgroSlate500
                                    )
                                }
                            }
                        }
                    }
                }

                val backupCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AgroOutline),
                        modifier = cardMod.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFFEF3C7)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Storage, contentDescription = null, tint = AgroAmber, modifier = Modifier.size(21.dp))
                                    }
                                    Column {
                                        Text("Cadangan Data Permanen (Backup)", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                                        Text(
                                            "Simpan file cadangan penuh JSON ke memori HP atau pulihkan dari file lama.",
                                            fontSize = 12.sp,
                                            color = AgroSlate500
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (lastBackupTs > 0L) AgroEmeraldBg else AgroAmberBg,
                                    border = BorderStroke(1.dp, if (lastBackupTs > 0L) AgroEmeraldBorder else AgroAmberBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (lastBackupTs > 0L) {
                                            "Terakhir dibackup manual: ${AgroFormatters.formatDateTime(lastBackupTs)}"
                                        } else {
                                            "Belum pernah melakukan backup manual. Disarankan simpan cadangan ke file JSON secara berkala."
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (lastBackupTs > 0L) AgroEmerald else Color(0xFF92400E),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val (bkSrc, bkMod) = rememberSpringPress()
                                    Button(
                                        onClick = { exportBackupJson() },
                                        interactionSource = bkSrc,
                                        modifier = bkMod.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AgroSlate900),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Simpan Backup (JSON)", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    val (rsSrc, rsMod) = rememberSpringPress()
                                    Button(
                                        onClick = { jsonPickerLauncher.launch(arrayOf("application/json", "*/*")) },
                                        interactionSource = rsSrc,
                                        modifier = rsMod.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFF1F5F9),
                                            contentColor = AgroSlate900
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Pulihkan (JSON)", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = Color(0xFFF1F5F9))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Butuh mulai dari data awal contoh?",
                                        fontSize = 11.5.sp,
                                        color = AgroSlate500
                                    )
                                    Text(
                                        "Reset Data Bawaan",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AgroRed,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showResetConfirm = true }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (splitTopCards) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        exportCard(Modifier.weight(1f).fillMaxHeight())
                        backupCard(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        exportCard(Modifier)
                        backupCard(Modifier)
                    }
                }
            }

            item {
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
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    "Cadangan Otomatis Perangkat (Tiap 4 Hari)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                                Text(
                                    "Menyimpan maksimal 3 titik pemulihan lokal secara otomatis di perangkat.",
                                    fontSize = 12.sp,
                                    color = AgroSlate500
                                )
                            }
                            AnimatedToggleSwitch(
                                checked = autoBackupOn,
                                onCheckedChange = onToggleAutoBackup
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${snapshots.size} snapshot tersimpan di database lokal",
                                fontSize = 12.sp,
                                color = AgroSlate500
                            )
                            OutlinedButton(
                                onClick = onCreateSnapshotNow,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Cadangkan Sekarang", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (snapshots.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFFF1F5F9))
                            snapshots.forEach { snap ->
                                val kindLabel = when (snap.kind) {
                                    "auto" -> "Otomatis"
                                    "safety" -> "Keamanan"
                                    else -> "Manual"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(AgroFormatters.formatDateTime(snap.ts), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate900)
                                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFF1F5F9)) {
                                                Text(
                                                    kindLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AgroSlate700,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            "${snap.productCount} barang · ${snap.transactionCount} mutasi",
                                            fontSize = 11.5.sp,
                                            color = AgroSlate500
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onRestoreSnapshotJson(snap.json) },
                                            shape = RoundedCornerShape(9.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Pulihkan", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                NativeShareHelper.shareTextFile(
                                                    context = context,
                                                    filename = "snapshot-agro-${snap.ts}.json",
                                                    content = snap.json,
                                                    mimeType = "application/json",
                                                    chooserTitle = "Unduh Snapshot JSON"
                                                )
                                            },
                                            shape = RoundedCornerShape(9.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text("Unduh", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AgroOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showStorageAccordion = !showStorageAccordion }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Lokasi Penyimpanan Data Perangkat",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AgroSlate900
                            )
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = AgroSlate500,
                                modifier = Modifier.graphicsLayer { rotationZ = chevronRot }
                            )
                        }
                        AnimatedVisibility(visible = showStorageAccordion) {
                            Text(
                                "Seluruh katalog barang, riwayat mutasi stok, catatan pengingat, dan cadangan otomatis disimpan 100% offline di database Room SQLite lokal perangkat Anda. Gunakan tombol Simpan Backup (JSON) jika ingin memindahkan data ke perangkat lain.",
                                fontSize = 12.5.sp,
                                color = AgroSlate500,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AgroOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    "Laporan Valuasi & Stok Gudang Agro Lestari",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                                Text(
                                    "Menampilkan ${filteredProducts.size} dari ${products.size} barang terdaftar",
                                    fontSize = 12.sp,
                                    color = AgroSlate500
                                )
                            }
                            if (needRestockCount > 0) {
                                val activeRestock = selectedStatus == "RESTOK"
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (activeRestock) AgroRed else AgroRedBg,
                                    border = BorderStroke(1.dp, AgroRedBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedStatus = if (activeRestock) "SEMUA" else "RESTOK"
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = if (activeRestock) Color.White else AgroRed,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            "$needRestockCount Perlu Restok",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (activeRestock) Color.White else AgroRed
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ValuationKpiTile(
                                title = "Total Modal Aset",
                                value = AgroFormatters.formatRupiah(totalModal),
                                sub = "Urutkan modal",
                                active = sortMode == ValuationSort.MODAL_DESC,
                                valueColor = AgroSlate900,
                                modifier = Modifier.weight(1f),
                                onClick = { sortMode = ValuationSort.MODAL_DESC }
                            )
                            ValuationKpiTile(
                                title = "Potensi Omset",
                                value = AgroFormatters.formatRupiah(totalOmset),
                                sub = "Urutkan omset",
                                active = sortMode == ValuationSort.OMSET_DESC,
                                valueColor = AgroPrimary,
                                modifier = Modifier.weight(1f),
                                onClick = { sortMode = ValuationSort.OMSET_DESC }
                            )
                            ValuationKpiTile(
                                title = "Estimasi Laba",
                                value = AgroFormatters.formatRupiah(totalLaba),
                                sub = "Margin $marginPct%",
                                active = sortMode == ValuationSort.LABA_DESC,
                                valueColor = AgroEmerald,
                                modifier = Modifier.weight(1f),
                                onClick = { sortMode = ValuationSort.LABA_DESC }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Cari SKU / nama barang…", fontSize = 12.5.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp)) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = Color(0xFFF8FAFC),
                                    focusedContainerColor = Color.White,
                                    unfocusedBorderColor = AgroOutline
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            AnimatedSlidingPillTabs(
                                items = listOf("Tabel", "Kartu"),
                                selectedIndex = viewModeIdx,
                                onSelect = { viewModeIdx = it },
                                containerColor = Color(0xFFF1F5F9),
                                defaultPillColor = Color.White,
                                selectedTextColor = AgroSlate900,
                                unselectedTextColor = AgroSlate500,
                                height = 46.dp,
                                cornerRadius = 12.dp,
                                modifier = Modifier.width(146.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChipPill("Semua Kategori", selectedCategory == "SEMUA") { selectedCategory = "SEMUA" }
                            categories.forEach { cat ->
                                FilterChipPill(cat, selectedCategory == cat) { selectedCategory = cat }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChipPill("Semua Status", selectedStatus == "SEMUA") { selectedStatus = "SEMUA" }
                            FilterChipPill("Aman", selectedStatus == "AMAN") { selectedStatus = "AMAN" }
                            FilterChipPill("Menipis", selectedStatus == "MENIPIS") { selectedStatus = "MENIPIS" }
                            FilterChipPill("Habis", selectedStatus == "HABIS") { selectedStatus = "HABIS" }
                        }

                        if (viewModeIdx == 0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, AgroOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val minTableWidth = 560.dp
                                    val tableWidth = if (maxWidth < minTableWidth) minTableWidth else maxWidth
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (maxWidth < minTableWidth) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                                    ) {
                                        Column(modifier = Modifier.width(tableWidth)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0xFFF8FAFC))
                                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text("SKU & BARANG", modifier = Modifier.weight(2f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500)
                                                Text("STOK", modifier = Modifier.weight(0.95f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                                Text("MODAL ASET", modifier = Modifier.weight(1.15f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                                Text("EST. LABA", modifier = Modifier.weight(1.1f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                            }
                                            HorizontalDivider(color = AgroOutline)

                                    filteredProducts.forEachIndexed { idx, p ->
                                        val isExpanded = expandedRowId == p.id
                                        val rowModal = (max(0.0, p.stock) * p.cost).roundToLong()
                                        val rowOmset = (max(0.0, p.stock) * p.price).roundToLong()
                                        val rowLaba = rowOmset - rowModal
                                        val st = AgroFormatters.getStockStatus(p)
                                        val stColor = when (st) {
                                            StockStatus.HABIS -> AgroRed
                                            StockStatus.MENIPIS -> AgroAmber
                                            StockStatus.AMAN -> AgroEmerald
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedRowId = if (isExpanded) null else p.id
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(2f).padding(end = 6.dp)) {
                                                    Text(p.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${p.sku} · ${p.category}", fontSize = 10.5.sp, color = AgroSlate500)
                                                }
                                                Text(
                                                    "${AgroFormatters.formatNumber(p.stock)} ${p.unit}",
                                                    modifier = Modifier.weight(0.95f),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = stColor,
                                                    textAlign = TextAlign.End
                                                )
                                                Text(
                                                    AgroFormatters.formatRupiah(rowModal),
                                                    modifier = Modifier.weight(1.15f),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AgroSlate900,
                                                    textAlign = TextAlign.End
                                                )
                                                Text(
                                                    AgroFormatters.formatRupiah(rowLaba),
                                                    modifier = Modifier.weight(1.1f),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AgroEmerald,
                                                    textAlign = TextAlign.End
                                                )
                                            }

                                            AnimatedVisibility(visible = isExpanded) {
                                                val health = if (p.minStock > 0.0) {
                                                    (p.stock / (p.minStock * 2.0)).toFloat().coerceIn(0f, 1f)
                                                } else if (p.stock > 0.0) 1f else 0f
                                                val marginRatio = if (p.price > 0L) {
                                                    ((p.price - p.cost).toFloat() / p.price.toFloat()).coerceIn(0f, 1f)
                                                } else 0f

                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(Color(0xFFF8FAFC))
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Text("Kesehatan Stok (${(health * 100).toInt()}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                                            AnimatedProgressGauge(progress = health, color = stColor, height = 7.dp)
                                                        }
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Text("Rasio Keuntungan (${(marginRatio * 100).toInt()}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                                            AnimatedProgressGauge(progress = marginRatio, color = AgroPrimary, height = 7.dp)
                                                        }
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            "Modal: ${AgroFormatters.formatRupiah(p.cost)} · Jual: ${AgroFormatters.formatRupiah(p.price)}",
                                                            fontSize = 11.5.sp,
                                                            color = AgroSlate700
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = Color.White,
                                                            border = BorderStroke(1.dp, AgroOutline),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable {
                                                                    clipboard.setText(AnnotatedString(p.sku))
                                                                    onToast("SKU ${p.sku} disalin")
                                                                }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp), tint = AgroSlate700)
                                                                Text("Salin SKU", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (idx != filteredProducts.lastIndex) {
                                            HorizontalDivider(color = Color(0xFFF1F5F9))
                                        }
                                    }
                                        }
                                    }
                                }
                            }
                        } else {
                            val cols = if (isWideScreen) 2 else 1
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                filteredProducts.chunked(cols).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { p ->
                                            val rowModal = (max(0.0, p.stock) * p.cost).roundToLong()
                                            val rowOmset = (max(0.0, p.stock) * p.price).roundToLong()
                                            val rowLaba = rowOmset - rowModal
                                            val st = AgroFormatters.getStockStatus(p)
                                            val stColor = when (st) {
                                                StockStatus.HABIS -> AgroRed
                                                StockStatus.MENIPIS -> AgroAmber
                                                StockStatus.AMAN -> AgroEmerald
                                            }
                                            val health = if (p.minStock > 0.0) {
                                                (p.stock / (p.minStock * 2.0)).toFloat().coerceIn(0f, 1f)
                                            } else if (p.stock > 0.0) 1f else 0f

                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.dp, AgroOutline),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                                            Text(p.sku, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, color = AgroSlate500)
                                                            Text(p.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AgroSlate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                        Text(
                                                            "${AgroFormatters.formatNumber(p.stock)} ${p.unit}",
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 12.5.sp,
                                                            color = stColor
                                                        )
                                                    }
                                                    Row(modifier = Modifier.fillMaxWidth()) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text("Modal Aset", fontSize = 10.sp, color = AgroSlate500)
                                                            Text(AgroFormatters.formatRupiah(rowModal), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate900)
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text("Potensi Omset", fontSize = 10.sp, color = AgroSlate500)
                                                            Text(AgroFormatters.formatRupiah(rowOmset), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                                                        }
                                                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                                            Text("Est. Laba", fontSize = 10.sp, color = AgroSlate500)
                                                            Text(AgroFormatters.formatRupiah(rowLaba), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroEmerald)
                                                        }
                                                    }
                                                    AnimatedProgressGauge(progress = health, color = stColor, height = 6.dp)
                                                }
                                            }
                                        }
                                        repeat(cols - rowItems.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(AgroPrimary, AgroPrimaryMid))
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("TOTAL VALUASI TERFILTER", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBBF7D0))
                                    Text("${filteredProducts.size} SKU Barang", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Modal: ${AgroFormatters.formatRupiah(totalModal)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("Omset: ${AgroFormatters.formatRupiah(totalOmset)} · Laba: ${AgroFormatters.formatRupiah(totalLaba)}", fontSize = 11.5.sp, color = Color(0xFFBBF7D0))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Data ke Bawaan?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Tindakan ini akan menyimpan snapshot pengaman terlebih dahulu, lalu mengembalikan data contoh awal gudang.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AgroRed),
                    onClick = {
                        onResetFactory()
                        showResetConfirm = false
                    }
                ) {
                    Text("Ya, Reset Sekarang", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ValuationKpiTile(
    title: String,
    value: String,
    sub: String,
    active: Boolean,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderCol by animateColorAsState(
        targetValue = if (active) AgroPrimary else AgroOutline,
        animationSpec = tween(180),
        label = "kpiTileBorder"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) AgroEmeraldBg.copy(alpha = 0.4f) else Color(0xFFF8FAFC),
        border = BorderStroke(if (active) 1.5.dp else 1.dp, borderCol),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, fontSize = 10.5.sp, color = AgroSlate500, maxLines = 1)
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) AgroPrimary else Color(0xFFF1F5F9),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else AgroSlate700,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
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
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        putExtra(android.content.Intent.EXTRA_SUBJECT, "Laporan Stok Gudang Agro Lestari")
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(android.content.Intent.createChooser(intent, "Bagikan Laporan PDF"))
}
