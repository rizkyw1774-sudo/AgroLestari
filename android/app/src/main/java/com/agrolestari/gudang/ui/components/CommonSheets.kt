package com.agrolestari.gudang.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.ui.theme.AgroAmber
import com.agrolestari.gudang.ui.theme.AgroAmberBg
import com.agrolestari.gudang.ui.theme.AgroAmberBorder
import com.agrolestari.gudang.ui.theme.AgroEmeraldBg
import com.agrolestari.gudang.ui.theme.AgroEmeraldBorder
import com.agrolestari.gudang.ui.theme.AgroOutline
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroPrimaryContainer
import com.agrolestari.gudang.ui.theme.AgroPrimaryMid
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroRedBg
import com.agrolestari.gudang.ui.theme.AgroSlate500
import com.agrolestari.gudang.ui.theme.AgroSlate700
import com.agrolestari.gudang.ui.theme.AgroSlate900
import com.agrolestari.gudang.util.AgroCsv
import com.agrolestari.gudang.util.AgroFormatters
import com.agrolestari.gudang.util.AgroSku
import com.agrolestari.gudang.util.NativeShareHelper
import com.agrolestari.gudang.util.ParsedCsvPayload
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PickerOption(
    val value: String,
    val label: String,
    val sku: String? = null,
    val subtitle: String? = null,
    val statusColor: Color? = null
)

@Composable
fun rememberSpringPress(pressedScale: Float = 0.94f): Pair<MutableInteractionSource, Modifier> {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "springPressScale"
    )
    return interactionSource to Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionPickerSheet(
    title: String,
    options: List<PickerOption>,
    selectedValue: String,
    searchable: Boolean = true,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isWide = LocalConfiguration.current.screenWidthDp >= 600
    var query by remember { mutableStateOf("") }
    val filtered = remember(options, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) options
        else options.filter {
            it.label.lowercase().contains(q) || (it.sku?.lowercase()?.contains(q) == true)
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = if (isWide) 16.dp else 0.dp, bottom = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 17.5.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                if (isWide) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = AgroSlate500)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (searchable && options.size > 6) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
            }
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                items(filtered) { opt ->
                    val isSelected = opt.value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(opt.value)
                                onDismiss()
                            }
                            .background(if (isSelected) AgroPrimaryContainer.copy(alpha = 0.48f) else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!opt.sku.isNullOrBlank()) {
                            Surface(
                                color = AgroEmeraldBg,
                                border = BorderStroke(1.dp, AgroEmeraldBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    opt.sku,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AgroPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            VerticalDivider(
                                modifier = Modifier.height(24.dp),
                                color = AgroOutline
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                opt.label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) AgroPrimary else AgroSlate900,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!opt.subtitle.isNullOrBlank()) {
                                Text(
                                    opt.subtitle,
                                    fontSize = 12.sp,
                                    color = opt.statusColor ?: AgroSlate500
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = AgroPrimary)
                        }
                    }
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                }
            }
        }
    }

    if (isWide) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.White) {
            content()
        }
    }
}

@Composable
fun ProductFormDialog(
    editing: ProductEntity?,
    products: List<ProductEntity>,
    categories: List<String>,
    units: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        sku: String,
        name: String,
        category: String,
        unit: String,
        cost: Long,
        price: Long,
        stock: Double,
        minStock: Double,
        location: String
    ) -> Unit
) {
    val existingSkus = remember(products) { products.map { it.sku } }
    var sku by remember(editing) {
        mutableStateOf(editing?.sku ?: AgroSku.next(categories.firstOrNull() ?: "Pupuk", existingSkus))
    }
    var skuIsAuto by remember(editing) { mutableStateOf(editing == null) }
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var category by remember(editing) { mutableStateOf(editing?.category ?: (categories.firstOrNull() ?: "Pupuk")) }
    var customCategory by remember { mutableStateOf("") }
    var unit by remember(editing) { mutableStateOf(editing?.unit ?: (units.firstOrNull() ?: "sak")) }
    var customUnit by remember { mutableStateOf("") }
    var cost by remember(editing) { mutableStateOf(editing?.cost?.toString() ?: "") }
    var price by remember(editing) { mutableStateOf(editing?.price?.toString() ?: "") }
    var stock by remember(editing) { mutableStateOf(editing?.stock?.let { AgroFormatters.formatNumber(it).replace(".", "").replace(",", ".") } ?: "") }
    var minStock by remember(editing) { mutableStateOf(editing?.minStock?.toString() ?: "5") }
    var location by remember(editing) { mutableStateOf(editing?.location ?: "") }

    var showCatSheet by remember { mutableStateOf(false) }
    var showUnitSheet by remember { mutableStateOf(false) }

    val costNum = cost.toLongOrNull() ?: 0L
    val priceNum = price.toLongOrNull() ?: 0L
    val duplicateSku = products.any {
        it.sku.equals(sku.trim(), ignoreCase = true) && it.id != editing?.id
    }

    var dialogVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { dialogVisible = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = dialogVisible,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        ) {
            Surface(
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AgroPrimary)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            if (editing == null) "Tambah Barang Baru" else "Edit Barang",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = sku,
                            onValueChange = {
                                sku = it.uppercase()
                                skuIsAuto = false
                            },
                            label = { Text("Kode / SKU *") },
                            isError = duplicateSku,
                            supportingText = {
                                if (duplicateSku) Text("Kode SKU sudah digunakan barang lain", color = AgroRed)
                                else if (skuIsAuto) Text("SKU otomatis sesuai kategori")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nama Barang *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showCatSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (category == "__custom__") "Kategori Baru…" else "Kategori: $category",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = { showUnitSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (unit == "__custom__") "Satuan Baru…" else "Satuan: $unit",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }

                        if (category == "__custom__") {
                            OutlinedTextField(
                                value = customCategory,
                                onValueChange = {
                                    customCategory = it
                                    if (editing == null && skuIsAuto && it.trim().isNotEmpty()) {
                                        sku = AgroSku.next(it.trim(), existingSkus)
                                    }
                                },
                                label = { Text("Nama Kategori Baru *") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (unit == "__custom__") {
                            OutlinedTextField(
                                value = customUnit,
                                onValueChange = { customUnit = it },
                                label = { Text("Nama Satuan Baru (mis. drum) *") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = cost,
                                onValueChange = { cost = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Harga Modal (Rp) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = price,
                                onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Harga Jual (Rp) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (cost.isNotEmpty() && price.isNotEmpty() && priceNum < costNum) {
                            Surface(
                                color = AgroAmberBg,
                                border = BorderStroke(1.dp, AgroAmberBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = AgroAmber, modifier = Modifier.size(18.dp))
                                    Text(
                                        "Harga jual (${AgroFormatters.formatRupiah(priceNum)}) lebih rendah dari modal (${AgroFormatters.formatRupiah(costNum)}).",
                                        fontSize = 12.sp,
                                        color = AgroAmber
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = stock,
                                onValueChange = { stock = it },
                                label = { Text("Stok Saat Ini *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = minStock,
                                onValueChange = { minStock = it },
                                label = { Text("Batas Minimum *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Lokasi Rak / Gudang") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val (cancelSrc, cancelMod) = rememberSpringPress()
                        OutlinedButton(
                            onClick = onDismiss,
                            interactionSource = cancelSrc,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).then(cancelMod)
                        ) {
                            Text("Batal")
                        }
                        val (saveSrc, saveMod) = rememberSpringPress()
                        Button(
                            enabled = sku.isNotBlank() && name.isNotBlank() && !duplicateSku,
                            colors = ButtonDefaults.buttonColors(containerColor = AgroPrimaryMid),
                            interactionSource = saveSrc,
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                val finalCat = if (category == "__custom__") customCategory.trim().ifEmpty { "Lainnya" } else category
                                val finalUnit = if (unit == "__custom__") customUnit.trim().ifEmpty { "pcs" } else unit
                                onSave(
                                    sku,
                                    name,
                                    finalCat,
                                    finalUnit,
                                    cost.toLongOrNull() ?: 0L,
                                    price.toLongOrNull() ?: 0L,
                                    stock.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    minStock.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    location
                                )
                                onDismiss()
                            },
                            modifier = Modifier.weight(1.4f).then(saveMod)
                        ) {
                            Text("Simpan Barang", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showCatSheet) {
        OptionPickerSheet(
            title = "Pilih Kategori",
            options = categories.map { PickerOption(it, it) } + PickerOption("__custom__", "+ Tambah kategori baru…"),
            selectedValue = category,
            onSelect = { picked ->
                category = picked
                if (editing == null && skuIsAuto && picked != "__custom__") {
                    sku = AgroSku.next(picked, existingSkus)
                }
            },
            onDismiss = { showCatSheet = false }
        )
    }

    if (showUnitSheet) {
        OptionPickerSheet(
            title = "Pilih Satuan",
            options = units.map { PickerOption(it, it) } + PickerOption("__custom__", "+ Tambah satuan baru…"),
            selectedValue = unit,
            onSelect = { unit = it },
            onDismiss = { showUnitSheet = false }
        )
    }
}

@Composable
fun ReminderFormDialog(
    onDismiss: () -> Unit,
    onSave: (text: String, remindInMinutes: Int?) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var remindDelayMin by remember { mutableStateOf<Int?>(60) }
    val scheduleOptions = remember {
        listOf(
            null to "Tanpa Jadwal",
            15 to "15 mnt",
            60 to "1 jam",
            180 to "3 jam",
            1440 to "24 jam"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Catatan Pengingat", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Isi catatan *") },
                    placeholder = { Text("Contoh: Update stok Benih Cabai di Shopee…") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Kirim pengingat ke notifikasi HP (aktif walau aplikasi ditutup):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AgroSlate700
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scheduleOptions.forEach { (mins, label) ->
                        FilterChip(
                            selected = remindDelayMin == mins,
                            onClick = { remindDelayMin = mins },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AgroPrimaryContainer,
                                selectedLabelColor = AgroPrimary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                shape = RoundedCornerShape(10.dp),
                onClick = {
                    onSave(text.trim(), remindDelayMin)
                    onDismiss()
                }
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationBottomSheet(
    products: List<ProductEntity>,
    snoozeMap: Map<String, Long>,
    deviceNotifEnabled: Boolean,
    notifIntervalMin: Int,
    onToggleDeviceNotif: (Boolean) -> Unit,
    onChangeIntervalMin: (Int) -> Unit,
    onSnooze: (String) -> Unit,
    onUnsnooze: (String) -> Unit,
    onRestock: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isWide = LocalConfiguration.current.screenWidthDp >= 600
    val now = System.currentTimeMillis()
    val alerts = remember(products) {
        products.filter { it.stock <= it.minStock }.sortedBy { it.stock }
    }
    val active = alerts.filter { (snoozeMap[it.id] ?: 0L) <= now }
    val snoozed = alerts.filter { (snoozeMap[it.id] ?: 0L) > now }
    val intervalOptions = remember {
        listOf(
            0 to "Mati",
            30 to "30 mnt",
            60 to "1 jam",
            240 to "4 jam",
            1440 to "Harian"
        )
    }
    val selectedIntervalIdx = remember(notifIntervalMin, deviceNotifEnabled) {
        if (!deviceNotifEnabled) 0
        else intervalOptions.indexOfFirst { it.first == notifIntervalMin }.let { if (it >= 0) it else 2 }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = if (isWide) 16.dp else 0.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Pengingat Stok & Jadwal", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                    Text(
                        if (alerts.isEmpty()) "Semua stok aman."
                        else "${active.size} barang perlu dipesan" + if (snoozed.isNotEmpty()) " · ${snoozed.size} ditunda" else "",
                        fontSize = 12.5.sp,
                        color = AgroSlate500
                    )
                }
                if (isWide) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = AgroSlate500)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AgroOutline),
                color = Color(0xFFF8FAFC)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("Notifikasi Latar Belakang", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AgroSlate900)
                            Text("Kirim pengingat ke bilah notifikasi HP walau aplikasi belum dibuka.", fontSize = 11.5.sp, color = AgroSlate500)
                        }
                        AnimatedToggleSwitch(
                            checked = deviceNotifEnabled,
                            onCheckedChange = onToggleDeviceNotif
                        )
                    }

                    AnimatedVisibility(visible = deviceNotifEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Frekuensi Cek Otomatis:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                            AnimatedSlidingPillTabs(
                                items = intervalOptions.map { it.second },
                                selectedIndex = selectedIntervalIdx,
                                onSelect = { idx ->
                                    val mins = intervalOptions[idx].first
                                    if (mins == 0) onToggleDeviceNotif(false)
                                    else onChangeIntervalMin(mins)
                                },
                                containerColor = Color(0xFFE2E8F0),
                                defaultPillColor = Color.White,
                                selectedTextColor = AgroSlate900,
                                unselectedTextColor = AgroSlate700,
                                height = 38.dp,
                                cornerRadius = 11.dp,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(active, key = { it.id }) { p ->
                    val isOut = p.stock <= 0.0
                    val ratio = if (isOut) 0f else (p.stock / maxOf(1.0, p.minStock)).toFloat().coerceIn(0.06f, 1f)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AgroOutline),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.sku, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = AgroPrimary, fontWeight = FontWeight.Bold)
                                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AgroSlate900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (isOut) "Stok habis" else "Sisa ${AgroFormatters.formatNumber(p.stock)} ${p.unit} · min ${AgroFormatters.formatNumber(p.minStock)}",
                                    fontSize = 12.sp,
                                    color = if (isOut) AgroRed else AgroAmber
                                )
                                Spacer(Modifier.height(6.dp))
                                AnimatedProgressGauge(
                                    progress = ratio,
                                    color = if (isOut) AgroRed else AgroAmber,
                                    trackColor = if (isOut) AgroRedBg else Color(0xFFF1F5F9),
                                    height = 5.dp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                val (restockSrc, restockMod) = rememberSpringPress()
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onRestock(p.id)
                                    },
                                    interactionSource = restockSrc,
                                    modifier = restockMod,
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Restok", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { onSnooze(p.id) }) {
                                    Text("Tunda 1 hari", fontSize = 11.sp, color = AgroSlate500)
                                }
                            }
                        }
                    }
                }

                items(snoozed, key = { "snz-${it.id}" }) { p ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AgroOutline),
                        color = Color(0xFFF8FAFC)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AgroSlate700)
                                Text(
                                    "Ditunda hingga ${AgroFormatters.formatShortTime(snoozeMap[p.id] ?: now)}",
                                    fontSize = 12.sp,
                                    color = AgroSlate500
                                )
                            }
                            TextButton(onClick = { onUnsnooze(p.id) }) {
                                Text("Aktifkan", color = AgroPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (isWide) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.White) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferBottomSheet(
    products: List<ProductEntity>,
    transactions: List<StockTransactionEntity>,
    onApplyBatchTransfer: (List<Triple<String, Double, String>>) -> Unit,
    onUpsertBatchCatalog: (List<ProductEntity>) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isWide = LocalConfiguration.current.screenWidthDp >= 600
    var tabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedQty = remember { mutableStateMapOf<String, Double>() }
    var recvStatusText by remember { mutableStateOf<String?>(null) }
    var parsedRecvPayload by remember { mutableStateOf<ParsedCsvPayload.Transfer?>(null) }
    var parsedCatStatus by remember { mutableStateOf<String?>(null) }
    var pendingCatProducts by remember { mutableStateOf<List<ProductEntity>>(emptyList()) }
    var doneSummary by remember { mutableStateOf<String?>(null) }

    val recvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
        val parsed = AgroCsv.parseAny(text)
        if (parsed !is ParsedCsvPayload.Transfer) {
            recvStatusText = "File tidak valid. Pilih file CSV transfer dari aplikasi Kasir."
            parsedRecvPayload = null
        } else if (parsed.from == "gudang") {
            recvStatusText = "File ini dibuat oleh Gudang sendiri, bukan dari Kasir."
            parsedRecvPayload = null
        } else if (transactions.any { it.note.contains("[${parsed.id}]") }) {
            recvStatusText = "File ${parsed.id} sudah pernah diterima agar stok tidak ganda."
            parsedRecvPayload = null
        } else {
            parsedRecvPayload = parsed
            recvStatusText = "Siap menerima ${parsed.items.size} baris barang (${parsed.id})."
        }
    }

    val catPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
        val parsed = AgroCsv.parseAny(text)
        if (parsed !is ParsedCsvPayload.Catalog) {
            parsedCatStatus = "File katalog CSV tidak valid."
            pendingCatProducts = emptyList()
            return@rememberLauncherForActivityResult
        }
        val reservedSkus = products.map { it.sku }.toMutableList()
        val ops = mutableListOf<ProductEntity>()
        for (it in parsed.items) {
            val match = products.find { p ->
                (it.sku.isNotBlank() && p.sku.equals(it.sku, ignoreCase = true)) ||
                    p.name.equals(it.name, ignoreCase = true)
            }
            if (match == null) {
                val nextSku = it.sku.ifBlank { AgroSku.next(it.category.ifBlank { "Lainnya" }, reservedSkus) }
                reservedSkus.add(nextSku)
                ops.add(
                    ProductEntity(
                        id = AgroFormatters.generateId("prod"),
                        sku = nextSku.uppercase(),
                        name = it.name,
                        category = it.category.ifBlank { "Lainnya" },
                        unit = it.unit.ifBlank { "pcs" },
                        cost = it.cost ?: 0L,
                        price = it.price ?: 0L,
                        stock = 0.0,
                        minStock = it.minStock ?: 0.0,
                        location = ""
                    )
                )
            } else {
                ops.add(
                    match.copy(
                        cost = it.cost ?: match.cost,
                        price = it.price ?: match.price,
                        category = it.category.ifBlank { match.category },
                        unit = it.unit.ifBlank { match.unit },
                        minStock = it.minStock ?: match.minStock
                    )
                )
            }
        }
        pendingCatProducts = ops
        parsedCatStatus = "Ditemukan ${ops.size} barang siap disinkronkan."
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = if (isWide) 16.dp else 0.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transfer Stok & Sinkron Barang", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                if (isWide) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = AgroSlate500)
                    }
                }
            }

            if (doneSummary != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedCheckmarkCircle()
                    Text("Transfer & Sinkron Berhasil", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                    Text(doneSummary!!, fontSize = 13.sp, color = AgroSlate500)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("Selesai", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                AnimatedSlidingPillTabs(
                    items = listOf("Kirim Kasir", "Terima Retur", "Sinkron CSV"),
                    selectedIndex = tabIndex,
                    onSelect = { tabIndex = it },
                    containerColor = Color(0xFFF1F5F9),
                    defaultPillColor = AgroPrimary,
                    selectedTextColor = Color.White,
                    unselectedTextColor = AgroSlate700,
                    height = 42.dp,
                    cornerRadius = 12.dp,
                    fontSize = 12.sp
                )

                AnimatedContent(
                    targetState = tabIndex,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 24 })
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "transferTabTransition"
                ) { currentTabIdx ->
                    Column(
                        modifier = Modifier.fillMaxWidth().animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (currentTabIdx) {
                            0 -> {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Cari nama atau SKU barang…") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val filtered = products.filter {
                                    searchQuery.isBlank() ||
                                        it.name.contains(searchQuery, ignoreCase = true) ||
                                        it.sku.contains(searchQuery, ignoreCase = true)
                                }
                                LazyColumn(
                                    modifier = Modifier.heightIn(max = 280.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(filtered, key = { it.id }) { p ->
                                        val q = selectedQty[p.id] ?: 0.0
                                        val out = p.stock <= 0.0
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, if (q > 0) AgroPrimary else AgroOutline),
                                            color = if (q > 0) AgroEmeraldBg else Color.White,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = !out) {
                                                    if (q > 0) selectedQty.remove(p.id) else selectedQty[p.id] = minOf(1.0, p.stock)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = q > 0,
                                                    enabled = !out,
                                                    onCheckedChange = { checked ->
                                                        if (checked) selectedQty[p.id] = minOf(1.0, p.stock) else selectedQty.remove(p.id)
                                                    },
                                                    colors = CheckboxDefaults.colors(checkedColor = AgroPrimary)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(p.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${p.sku} · Stok ${AgroFormatters.formatNumber(p.stock)} ${p.unit}", fontSize = 11.sp, color = AgroSlate500)
                                                }
                                                if (!out && q > 0) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        IconButton(
                                                            onClick = {
                                                                val next = q - 1.0
                                                                if (next <= 0.0) selectedQty.remove(p.id) else selectedQty[p.id] = next
                                                            },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        }
                                                        Text("${AgroFormatters.formatNumber(q)}", fontWeight = FontWeight.ExtraBold, color = AgroPrimary, fontSize = 13.sp)
                                                        IconButton(
                                                            onClick = {
                                                                val next = minOf(p.stock, q + 1.0)
                                                                selectedQty[p.id] = next
                                                            },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        }
                                                    }
                                                } else if (out) {
                                                    Text("Habis", fontSize = 12.sp, color = AgroRed, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                                val (sendSrc, sendMod) = rememberSpringPress()
                                Button(
                                    enabled = selectedQty.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                    interactionSource = sendSrc,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = sendMod.fillMaxWidth().height(46.dp),
                                    onClick = {
                                        val stamps = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date())
                                        val id = "TRF-G-$stamps"
                                        val entries = selectedQty.entries.mapNotNull { (pid, qty) ->
                                            val prod = products.find { it.id == pid } ?: return@mapNotNull null
                                            Triple(prod, qty, Triple(pid, -qty, "Transfer ke Kasir [$id]"))
                                        }
                                        onApplyBatchTransfer(entries.map { it.third })
                                        val rows = listOf(
                                            listOf("#AGRO-TRANSFER", id, "gudang", Date().toString()),
                                            listOf("SKU", "Nama Barang", "Satuan", "Jumlah")
                                        ) + entries.map { (p, qty, _) -> listOf(p.sku, p.name, p.unit, qty) }
                                        val csv = AgroCsv.build(rows)
                                        NativeShareHelper.shareTextFile(context, "$id.csv", csv, "text/csv", "Kirim Transfer $id ke Kasir")
                                        val count = entries.size
                                        selectedQty.clear()
                                        onToast("File transfer $id.csv dibuat")
                                        doneSummary = "$count barang dikurangi dan siap dibagikan ke kasir ($id.csv)."
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Bagikan Transfer (${selectedQty.size} Barang)", fontWeight = FontWeight.Bold)
                                }
                            }

                            1 -> {
                                Text(
                                    "Pilih file CSV transfer dari aplikasi Kasir untuk menambahkan stok retur ke gudang.",
                                    fontSize = 13.sp,
                                    color = AgroSlate700
                                )
                                OutlinedButton(
                                    onClick = { recvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text("Pilih File Transfer CSV", fontWeight = FontWeight.Bold)
                                }
                                if (recvStatusText != null) {
                                    Text(recvStatusText!!, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                                }
                                Button(
                                    enabled = parsedRecvPayload != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    onClick = {
                                        val p = parsedRecvPayload ?: return@Button
                                        val batch = p.items.mapNotNull { it ->
                                            val match = products.find { x ->
                                                (it.sku.isNotBlank() && x.sku.equals(it.sku, ignoreCase = true)) ||
                                                    x.name.equals(it.name, ignoreCase = true)
                                            } ?: return@mapNotNull null
                                            Triple(match.id, it.qty, "Retur dari Kasir [${p.id}]")
                                        }
                                        onApplyBatchTransfer(batch)
                                        onToast("Retur ${batch.size} barang ditambahkan ke stok")
                                        doneSummary = "Retur ${batch.size} barang telah ditambahkan ke stok gudang."
                                    }
                                ) {
                                    Text("Terima & Tambah Stok", fontWeight = FontWeight.Bold)
                                }
                            }

                            else -> {
                                OutlinedButton(
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = {
                                        val sorted = products.sortedBy { it.sku }
                                        val rows = listOf(
                                            listOf("#AGRO-KATALOG", "", "gudang", Date().toString()),
                                            listOf("SKU", "Nama Barang", "Kategori", "Satuan", "Harga Modal", "Harga Jual", "Stok Minimum")
                                        ) + sorted.map { listOf(it.sku, it.name, it.category, it.unit, it.cost, it.price, it.minStock) }
                                        val csv = AgroCsv.build(rows)
                                        NativeShareHelper.shareTextFile(context, "KATALOG-GUDANG.csv", csv, "text/csv", "Bagikan Katalog Gudang")
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Bagikan Katalog CSV (${products.size} barang)", fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = { catPicker.launch(arrayOf("text/csv", "*/*")) }
                                ) {
                                    Text("Impor File Katalog CSV", fontWeight = FontWeight.Bold)
                                }

                                TextButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        val rawCsv = context.resources.openRawResource(com.agrolestari.gudang.R.raw.template_katalog_agro)
                                            .bufferedReader()
                                            .use { it.readText() }
                                        NativeShareHelper.shareTextFile(
                                            context,
                                            "TEMPLATE-KATALOG-AGRO.csv",
                                            "\uFEFF$rawCsv",
                                            "text/csv",
                                            "Bagikan Template Katalog CSV"
                                        )
                                    }
                                ) {
                                    Text("Bagikan Contoh Template CSV Kosong", fontSize = 12.sp, color = AgroPrimary)
                                }

                                if (parsedCatStatus != null) {
                                    Text(parsedCatStatus!!, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                                }

                                val (syncSrc, syncMod) = rememberSpringPress()
                                Button(
                                    enabled = pendingCatProducts.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                    interactionSource = syncSrc,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp).then(syncMod),
                                    onClick = {
                                        onUpsertBatchCatalog(pendingCatProducts)
                                        doneSummary = "Sinkronisasi katalog berhasil (${pendingCatProducts.size} barang)."
                                    }
                                ) {
                                    Text("Terapkan Sinkron (${pendingCatProducts.size} barang)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isWide) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    } else {
        val transferSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = transferSheetState, containerColor = Color.White) {
            content()
        }
    }
}
