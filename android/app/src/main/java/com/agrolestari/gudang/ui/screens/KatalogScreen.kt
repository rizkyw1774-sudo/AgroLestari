package com.agrolestari.gudang.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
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
import com.agrolestari.gudang.ui.viewmodel.KatalogStatusFilter
import com.agrolestari.gudang.util.AgroFormatters

@Composable
fun KatalogScreen(
    products: List<ProductEntity>,
    categories: List<String>,
    searchQuery: String,
    selectedCategory: String,
    selectedStatus: KatalogStatusFilter,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onStatusChange: (KatalogStatusFilter) -> Unit,
    onResetFilters: () -> Unit,
    onAddProduct: () -> Unit,
    onEditProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onQuickTransaction: (String, String) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<ProductEntity?>(null) }
    var showStatusPicker by remember { mutableStateOf(false) }

    val filtered = remember(products, searchQuery, selectedCategory, selectedStatus) {
        val q = searchQuery.trim().lowercase()
        products.filter { p ->
            val st = AgroFormatters.getStockStatus(p)
            val matchSearch = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            val matchCat = selectedCategory == "SEMUA" || p.category == selectedCategory
            val matchStatus = when (selectedStatus) {
                KatalogStatusFilter.SEMUA -> true
                KatalogStatusFilter.PERLU_RESTOK -> p.stock <= p.minStock
                KatalogStatusFilter.AMAN -> st == StockStatus.AMAN
                KatalogStatusFilter.MENIPIS -> st == StockStatus.MENIPIS
                KatalogStatusFilter.HABIS -> st == StockStatus.HABIS
            }
            matchSearch && matchCat && matchStatus
        }
    }

    val statusLabel = remember(selectedStatus) {
        when (selectedStatus) {
            KatalogStatusFilter.SEMUA -> "Semua Status Stok"
            KatalogStatusFilter.PERLU_RESTOK -> "Perlu Restok (Menipis & Habis)"
            KatalogStatusFilter.AMAN -> "Stok Aman"
            KatalogStatusFilter.MENIPIS -> "Stok Menipis"
            KatalogStatusFilter.HABIS -> "Stok Habis"
        }
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCategory != "SEMUA" ||
        selectedStatus != KatalogStatusFilter.SEMUA

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth
        val isWideTable = widthDp >= 640.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (isWideTable) 20.dp else 14.dp, vertical = 16.dp),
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
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (isWideTable) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        "Katalog & Master Barang Gudang",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AgroSlate900
                                    )
                                    Text(
                                        "Kelola nama barang, kategori, satuan kemasan, dan harga modal/jual.",
                                        fontSize = 12.5.sp,
                                        color = AgroSlate500
                                    )
                                }
                                val (addSrc, addMod) = rememberSpringPress()
                                Button(
                                    onClick = onAddProduct,
                                    interactionSource = addSrc,
                                    modifier = addMod.height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimaryMid)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tambah Barang Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Katalog & Master Barang Gudang",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                                Text(
                                    "Kelola nama barang, kategori, satuan kemasan, dan harga modal/jual.",
                                    fontSize = 12.sp,
                                    color = AgroSlate500
                                )
                                val (addSrc, addMod) = rememberSpringPress()
                                Button(
                                    onClick = onAddProduct,
                                    interactionSource = addSrc,
                                    modifier = addMod.fillMaxWidth().height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimaryMid)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tambah Barang Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }

                        if (isWideTable) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchChange,
                                    placeholder = { Text("Cari nama barang, SKU, atau kategori…", fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchChange("") }) {
                                                Icon(Icons.Default.Close, contentDescription = "Hapus pencarian", modifier = Modifier.size(16.dp))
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
                                    modifier = Modifier.weight(1.3f)
                                )

                                StatusFilterTrigger(
                                    label = statusLabel,
                                    onClick = { showStatusPicker = true },
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, AgroOutline),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "Menampilkan ${filtered.size} barang",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AgroSlate700
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchChange,
                                    placeholder = { Text("Cari nama barang, SKU, atau kategori…", fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchChange("") }) {
                                                Icon(Icons.Default.Close, contentDescription = "Hapus pencarian", modifier = Modifier.size(16.dp))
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
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusFilterTrigger(
                                        label = statusLabel,
                                        onClick = { showStatusPicker = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, AgroOutline),
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${filtered.size} brg",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AgroSlate700
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryFilterPill(
                                label = "Semua",
                                selected = selectedCategory == "SEMUA",
                                onClick = { onCategoryChange("SEMUA") }
                            )
                            categories.forEach { cat ->
                                CategoryFilterPill(
                                    label = cat,
                                    selected = selectedCategory == cat,
                                    onClick = { onCategoryChange(cat) }
                                )
                            }
                            if (hasActiveFilters) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AgroRedBg,
                                    border = BorderStroke(1.dp, AgroRedBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onResetFilters() }
                                ) {
                                    Text(
                                        "Reset Filter",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AgroRed,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AgroOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Tidak ada barang yang cocok dengan filter.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AgroSlate700
                            )
                            OutlinedButton(onClick = onResetFilters, shape = RoundedCornerShape(10.dp)) {
                                Text("Tampilkan Semua Barang", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (isWideTable) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AgroOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("BARANG & SKU", modifier = Modifier.weight(2.3f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500)
                                Text("KATEGORI", modifier = Modifier.weight(1.1f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500)
                                Text("HARGA MODAL", modifier = Modifier.weight(1.1f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                Text("HARGA JUAL", modifier = Modifier.weight(1.1f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                Text("STOK FISIK", modifier = Modifier.weight(1.05f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                                Text("STATUS", modifier = Modifier.weight(0.95f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.Center)
                                Text("AKSI", modifier = Modifier.weight(1.75f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate500, textAlign = TextAlign.End)
                            }
                            HorizontalDivider(color = AgroOutline)

                            filtered.forEachIndexed { idx, p ->
                                KatalogTableRow(
                                    product = p,
                                    onQuickTransaction = { onQuickTransaction(p.id, "KELUAR") },
                                    onEdit = { onEditProduct(p) },
                                    onDelete = { pendingDelete = p }
                                )
                                if (idx != filtered.lastIndex) {
                                    HorizontalDivider(color = Color(0xFFF1F5F9))
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { p ->
                    KatalogMobileCard(
                        product = p,
                        onQuickTransaction = { onQuickTransaction(p.id, "KELUAR") },
                        onEdit = { onEditProduct(p) },
                        onDelete = { pendingDelete = p }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showStatusPicker) {
        OptionPickerSheet(
            title = "Filter Status Stok",
            options = listOf(
                PickerOption(KatalogStatusFilter.SEMUA.name, "Semua Status Stok"),
                PickerOption(KatalogStatusFilter.PERLU_RESTOK.name, "Perlu Restok (Menipis & Habis)"),
                PickerOption(KatalogStatusFilter.AMAN.name, "Stok Aman"),
                PickerOption(KatalogStatusFilter.MENIPIS.name, "Stok Menipis"),
                PickerOption(KatalogStatusFilter.HABIS.name, "Stok Habis")
            ),
            selectedValue = selectedStatus.name,
            searchable = false,
            onSelect = { raw ->
                KatalogStatusFilter.entries.firstOrNull { it.name == raw }?.let(onStatusChange)
            },
            onDismiss = { showStatusPicker = false }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Barang?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Yakin menghapus \"${target.name}\" (${target.sku}) dari katalog gudang?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AgroRed),
                    onClick = {
                        onDeleteProduct(target)
                        pendingDelete = null
                    }
                ) {
                    Text("Ya, Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun StatusFilterTrigger(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, AgroOutline),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = AgroSlate900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = AgroSlate500, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) AgroPrimary else Color(0xFFF1F5F9),
        animationSpec = tween(180),
        label = "catPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else AgroSlate700,
        animationSpec = tween(180),
        label = "catPillFg"
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun KatalogTableRow(
    product: ProductEntity,
    onQuickTransaction: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val status = AgroFormatters.getStockStatus(product)
    val stockColor = when (status) {
        StockStatus.HABIS -> AgroRed
        StockStatus.MENIPIS -> AgroAmber
        StockStatus.AMAN -> AgroSlate900
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(2.3f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                product.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = AgroSlate900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    product.sku,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = AgroSlate500
                )
                if (product.location.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = AgroSlate500, modifier = Modifier.size(11.dp))
                        Text(product.location, fontSize = 11.sp, color = AgroSlate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1.1f)) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFF1F5F9)
            ) {
                Text(
                    product.category,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AgroSlate700,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Text(
            AgroFormatters.formatRupiah(product.cost),
            modifier = Modifier.weight(1.1f),
            fontSize = 12.5.sp,
            color = AgroSlate700,
            textAlign = TextAlign.End
        )

        Text(
            AgroFormatters.formatRupiah(product.price),
            modifier = Modifier.weight(1.1f),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = AgroSlate900,
            textAlign = TextAlign.End
        )

        Column(modifier = Modifier.weight(1.05f), horizontalAlignment = Alignment.End) {
            Text(
                "${AgroFormatters.formatNumber(product.stock)} ${product.unit}",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = stockColor
            )
            Text(
                "Min: ${AgroFormatters.formatNumber(product.minStock)}",
                fontSize = 10.5.sp,
                color = AgroSlate500
            )
        }

        Box(modifier = Modifier.weight(0.95f), contentAlignment = Alignment.Center) {
            StockStatusBadge(status)
        }

        Row(
            modifier = Modifier.weight(1.75f),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (trxSrc, trxMod) = rememberSpringPress()
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AgroEmeraldBg,
                border = BorderStroke(1.dp, AgroEmeraldBorder),
                modifier = trxMod
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(interactionSource = trxSrc, indication = null) { onQuickTransaction() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = null, tint = AgroPrimary, modifier = Modifier.size(13.dp))
                    Text("Catat Stok", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit barang", tint = AgroSlate700, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus barang", tint = AgroRed, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun KatalogMobileCard(
    product: ProductEntity,
    onQuickTransaction: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val status = AgroFormatters.getStockStatus(product)
    val stockColor = when (status) {
        StockStatus.HABIS -> AgroRed
        StockStatus.MENIPIS -> AgroAmber
        StockStatus.AMAN -> AgroPrimary
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(product.sku, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = AgroSlate500)
                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFF1F5F9)) {
                            Text(
                                product.category,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AgroSlate700,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AgroSlate900)
                    if (product.location.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = AgroSlate500, modifier = Modifier.size(12.dp))
                            Text(product.location, fontSize = 11.5.sp, color = AgroSlate500)
                        }
                    }
                }
                StockStatusBadge(status)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Modal", fontSize = 10.5.sp, color = AgroSlate500)
                        Text(AgroFormatters.formatRupiah(product.cost), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Jual", fontSize = 10.5.sp, color = AgroSlate500)
                        Text(AgroFormatters.formatRupiah(product.price), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate900)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Stok (Min ${AgroFormatters.formatNumber(product.minStock)})", fontSize = 10.5.sp, color = AgroSlate500)
                        Text(
                            "${AgroFormatters.formatNumber(product.stock)} ${product.unit}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = stockColor
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (trxSrc, trxMod) = rememberSpringPress()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AgroEmeraldBg,
                    border = BorderStroke(1.dp, AgroEmeraldBorder),
                    modifier = trxMod
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(interactionSource = trxSrc, indication = null) { onQuickTransaction() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.SwapVert, contentDescription = null, tint = AgroPrimary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Catat Stok", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                    }
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AgroRedBg,
                    border = BorderStroke(1.dp, AgroRedBorder),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDelete() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = AgroRed, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StockStatusBadge(status: StockStatus) {
    val (bg, border, fg) = when (status) {
        StockStatus.AMAN -> Triple(AgroEmeraldBg, AgroEmeraldBorder, AgroEmerald)
        StockStatus.MENIPIS -> Triple(AgroAmberBg, AgroAmberBorder, AgroAmber)
        StockStatus.HABIS -> Triple(AgroRedBg, AgroRedBorder, AgroRed)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            status.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
