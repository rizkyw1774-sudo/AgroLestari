package com.agrolestari.gudang.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
import com.agrolestari.gudang.ui.components.OptionPickerSheet
import com.agrolestari.gudang.ui.components.PickerOption
import com.agrolestari.gudang.ui.theme.AgroAmber
import com.agrolestari.gudang.ui.theme.AgroAmberBg
import com.agrolestari.gudang.ui.theme.AgroEmerald
import com.agrolestari.gudang.ui.theme.AgroEmeraldBg
import com.agrolestari.gudang.ui.theme.AgroEmeraldBorder
import com.agrolestari.gudang.ui.theme.AgroOutline
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroPrimaryContainer
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroRedBg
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
    var showStatusSheet by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ProductEntity?>(null) }

    val filtered = remember(products, searchQuery, selectedCategory, selectedStatus) {
        val q = searchQuery.trim().lowercase()
        products.filter { p ->
            val matchQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.location.lowercase().contains(q)
            val matchCat = selectedCategory == "SEMUA" || p.category.equals(selectedCategory, ignoreCase = true)
            val st = AgroFormatters.getStockStatus(p)
            val matchStatus = when (selectedStatus) {
                KatalogStatusFilter.SEMUA -> true
                KatalogStatusFilter.PERLU_RESTOK -> st == StockStatus.MENIPIS || st == StockStatus.HABIS
                KatalogStatusFilter.AMAN -> st == StockStatus.AMAN
                KatalogStatusFilter.MENIPIS -> st == StockStatus.MENIPIS
                KatalogStatusFilter.HABIS -> st == StockStatus.HABIS
            }
            matchQuery && matchCat && matchStatus
        }.sortedBy { it.name.lowercase() }
    }

    val statusLabel = when (selectedStatus) {
        KatalogStatusFilter.SEMUA -> "Semua Status"
        KatalogStatusFilter.PERLU_RESTOK -> "Perlu Restok"
        KatalogStatusFilter.AMAN -> "Stok Aman"
        KatalogStatusFilter.MENIPIS -> "Stok Menipis"
        KatalogStatusFilter.HABIS -> "Stok Habis"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoCol = maxWidth >= 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isTwoCol) 20.dp else 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Cari nama, SKU, atau rak…", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Bersihkan")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onAddProduct,
                            colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah Barang", modifier = Modifier.size(20.dp))
                            if (isTwoCol) {
                                Spacer(Modifier.width(6.dp))
                                Text("Tambah", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                        FilterChip(
                            selected = selectedStatus != KatalogStatusFilter.SEMUA,
                            onClick = { showStatusSheet = true },
                            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(statusLabel, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AgroPrimaryContainer,
                                selectedLabelColor = AgroPrimary
                            )
                        )

                        val catChips = remember(categories) { listOf("SEMUA") + categories }
                        catChips.forEach { cat ->
                            val active = selectedCategory == cat
                            FilterChip(
                                selected = active,
                                onClick = { onCategoryChange(cat) },
                                label = { Text(if (cat == "SEMUA") "Semua Kategori" else cat, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AgroPrimaryContainer,
                                    selectedLabelColor = AgroPrimary
                                )
                            )
                        }
                    }

                    if (searchQuery.isNotBlank() || selectedCategory != "SEMUA" || selectedStatus != KatalogStatusFilter.SEMUA) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Menampilkan ${filtered.size} dari ${products.size} barang", fontSize = 12.sp, color = AgroSlate500)
                            TextButton(onClick = onResetFilters, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                Text("Reset Filter", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(com.agrolestari.gudang.R.drawable.ic_agro_brand),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Barang tidak ditemukan", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = AgroSlate900)
                    Spacer(Modifier.height(6.dp))
                    Text("Coba ubah kata kunci pencarian atau reset filter kategori & status.", fontSize = 13.sp, color = AgroSlate500)
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(onClick = onResetFilters) {
                        Text("Tampilkan Semua Barang")
                    }
                }
            } else if (isTwoCol) {
                val rows = remember(filtered) { filtered.chunked(2) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rows, key = { pair -> pair.joinToString("-") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KatalogProductCard(
                                p = pair[0],
                                modifier = Modifier.weight(1f),
                                onQuickTransaction = onQuickTransaction,
                                onEditProduct = onEditProduct,
                                onRequestDelete = { deleteCandidate = pair[0] }
                            )
                            if (pair.size > 1) {
                                KatalogProductCard(
                                    p = pair[1],
                                    modifier = Modifier.weight(1f),
                                    onQuickTransaction = onQuickTransaction,
                                    onEditProduct = onEditProduct,
                                    onRequestDelete = { deleteCandidate = pair[1] }
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        KatalogProductCard(
                            p = p,
                            modifier = Modifier.fillMaxWidth(),
                            onQuickTransaction = onQuickTransaction,
                            onEditProduct = onEditProduct,
                            onRequestDelete = { deleteCandidate = p }
                        )
                    }
                }
            }
        }
    }

    if (showStatusSheet) {
        OptionPickerSheet(
            title = "Filter Status Stok",
            searchable = false,
            options = listOf(
                PickerOption(KatalogStatusFilter.SEMUA.name, "Semua Status"),
                PickerOption(KatalogStatusFilter.PERLU_RESTOK.name, "Perlu Restok (Menipis & Habis)"),
                PickerOption(KatalogStatusFilter.AMAN.name, "Stok Aman"),
                PickerOption(KatalogStatusFilter.MENIPIS.name, "Stok Menipis"),
                PickerOption(KatalogStatusFilter.HABIS.name, "Stok Habis")
            ),
            selectedValue = selectedStatus.name,
            onSelect = { onStatusChange(KatalogStatusFilter.valueOf(it)) },
            onDismiss = { showStatusSheet = false }
        )
    }

    val pendingDelete = deleteCandidate
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Barang?", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text("Barang \"${pendingDelete.name}\" (${pendingDelete.sku}) akan dihapus dari daftar katalog. Riwayat transaksi lama tetap tersimpan.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AgroRed),
                    onClick = {
                        onDeleteProduct(pendingDelete)
                        deleteCandidate = null
                    }
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun KatalogProductCard(
    p: ProductEntity,
    modifier: Modifier = Modifier,
    onQuickTransaction: (String, String) -> Unit,
    onEditProduct: (ProductEntity) -> Unit,
    onRequestDelete: () -> Unit
) {
    val status = AgroFormatters.getStockStatus(p)
    val statusColor = when (status) {
        StockStatus.HABIS -> AgroRed
        StockStatus.MENIPIS -> AgroAmber
        StockStatus.AMAN -> AgroEmerald
    }
    val statusBg = when (status) {
        StockStatus.HABIS -> AgroRedBg
        StockStatus.MENIPIS -> AgroAmberBg
        StockStatus.AMAN -> AgroEmeraldBg
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = AgroEmeraldBg,
                        border = BorderStroke(1.dp, AgroEmeraldBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            p.sku,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgroPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            p.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AgroSlate700,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(color = statusBg, shape = RoundedCornerShape(99.dp)) {
                    Text(
                        AgroFormatters.stockStatusLabel(p),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                p.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AgroSlate900,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (p.location.isNotBlank()) {
                Text("Lokasi: ${p.location}", fontSize = 12.sp, color = AgroSlate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Stok Tersedia", fontSize = 11.sp, color = AgroSlate500)
                    Text(
                        "${AgroFormatters.formatNumber(p.stock)} ${p.unit}",
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor
                    )
                    Text("Min: ${AgroFormatters.formatNumber(p.minStock)} ${p.unit}", fontSize = 11.sp, color = AgroSlate500)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Modal: ${AgroFormatters.formatRupiah(p.cost)}", style = TextStyle(fontFeatureSettings = "tnum"), fontSize = 12.sp, color = AgroSlate700)
                    Text(
                        "Jual: ${AgroFormatters.formatRupiah(p.price)}",
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AgroPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onQuickTransaction(p.id, if (status == StockStatus.AMAN) "KELUAR" else "MASUK") },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (status == StockStatus.AMAN) "Catat Stok" else "Restok", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onEditProduct(p) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp)
                }
                IconButton(onClick = onRequestDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = AgroRed)
                }
            }
        }
    }
}
