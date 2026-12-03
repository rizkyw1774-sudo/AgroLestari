package com.agrolestari.gudang.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrolestari.gudang.data.model.CategoryBreakdown
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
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
import com.agrolestari.gudang.util.AgroFormatters
import kotlin.math.max
import kotlin.math.roundToLong

@Composable
fun DashboardScreen(
    products: List<ProductEntity>,
    transactions: List<StockTransactionEntity>,
    reminders: List<SyncReminderEntity>,
    onOpenKatalogRestock: () -> Unit,
    onQuickRestock: (String) -> Unit,
    onAddReminderClick: () -> Unit,
    onToggleReminder: (SyncReminderEntity) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenAllTransactions: () -> Unit
) {
    val lowStockList = remember(products) {
        products.filter { it.stock <= it.minStock }.sortedBy { it.stock }
    }
    val totalValuation = remember(products) {
        products.sumOf { (max(0.0, it.stock) * it.cost).roundToLong() }
    }
    val totalRevenuePotential = remember(products) {
        products.sumOf { (max(0.0, it.stock) * it.price).roundToLong() }
    }
    val estimatedProfit = totalRevenuePotential - totalValuation

    val categoryBreakdown = remember(products) {
        products.groupBy { it.category }
            .map { (cat, list) ->
                CategoryBreakdown(
                    category = cat,
                    count = list.size,
                    totalValue = list.sumOf { (max(0.0, it.stock) * it.cost).roundToLong() }
                )
            }
            .sortedByDescending { it.totalValue }
    }

    val recentTransactions = remember(transactions) { transactions.take(5) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Row 1: Compact counts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AgroOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = AgroPrimary, modifier = Modifier.size(16.dp))
                            Text("Total Barang (SKU)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate500)
                        }
                        Text(
                            "${products.size} Item",
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AgroSlate900,
                            maxLines = 1
                        )
                        Text("Terdaftar di database lokal", fontSize = 11.sp, color = AgroSlate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenKatalogRestock() },
                    shape = RoundedCornerShape(18.dp),
                    color = if (lowStockList.isNotEmpty()) AgroAmberBg else Color.White,
                    border = BorderStroke(1.dp, if (lowStockList.isNotEmpty()) AgroAmberBorder else AgroOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (lowStockList.isNotEmpty()) AgroAmber else AgroEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Perlu Restok", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (lowStockList.isNotEmpty()) AgroAmber else AgroSlate500)
                        }
                        Text(
                            "${lowStockList.size} Barang",
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (lowStockList.isNotEmpty()) AgroAmber else AgroEmerald,
                            maxLines = 1
                        )
                        Text("Ketuk untuk filter katalog →", fontSize = 11.sp, color = AgroSlate700, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Row 2 & 3: Dedicated non-overlapping financial cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AgroOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Total Nilai Aset (Modal)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate500)
                        Text(
                            AgroFormatters.formatRupiah(totalValuation),
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AgroSlate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Nilai total persediaan dihitung dari harga modal saat ini", fontSize = 11.sp, color = AgroSlate500)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = AgroEmeraldBg,
                    border = BorderStroke(1.dp, AgroEmeraldBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Perkiraan Omset Penjualan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroPrimary)
                        Text(
                            AgroFormatters.formatRupiah(totalRevenuePotential),
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AgroPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Estimasi laba kotor: ${AgroFormatters.formatRupiah(estimatedProfit)}",
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AgroEmerald
                        )
                    }
                }
            }
        }

        // Low stock alert section
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Stok Menipis & Habis", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                            Text("Segera lakukan pemesanan ke distributor", fontSize = 12.sp, color = AgroSlate500)
                        }
                        if (lowStockList.isNotEmpty()) {
                            TextButton(onClick = onOpenKatalogRestock) {
                                Text("Semua", fontWeight = FontWeight.Bold, color = AgroPrimary)
                            }
                        }
                    }

                    if (lowStockList.isEmpty()) {
                        Surface(
                            color = AgroEmeraldBg,
                            border = BorderStroke(1.dp, AgroEmeraldBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Semua persediaan barang dalam kondisi aman di atas batas minimum.",
                                fontSize = 13.sp,
                                color = AgroPrimary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        lowStockList.take(5).forEach { item ->
                            val isOut = item.stock <= 0.0
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isOut) AgroRedBg else AgroAmberBg,
                                border = BorderStroke(1.dp, if (isOut) AgroRedBorder else AgroAmberBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.sku,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOut) AgroRed else AgroAmber
                                        )
                                        Text(
                                            item.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = AgroSlate900,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (isOut) "Stok Habis (Min ${AgroFormatters.formatNumber(item.minStock)} ${item.unit})"
                                            else "Sisa ${AgroFormatters.formatNumber(item.stock)} ${item.unit} · Min ${AgroFormatters.formatNumber(item.minStock)}",
                                            fontSize = 11.sp,
                                            color = if (isOut) AgroRed else AgroAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Button(
                                        onClick = { onQuickRestock(item.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Restok", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Valuation Breakdown
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sebaran Nilai per Kategori", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                    if (categoryBreakdown.isEmpty()) {
                        Text("Belum ada data barang.", fontSize = 13.sp, color = AgroSlate500)
                    } else {
                        val denom = maxOf(1L, totalValuation)
                        categoryBreakdown.forEach { cat ->
                            val ratio = (cat.totalValue.toFloat() / denom.toFloat()).coerceIn(0.02f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${cat.category} (${cat.count} SKU)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AgroSlate700)
                                    Text(
                                        AgroFormatters.formatRupiah(cat.totalValue),
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AgroPrimary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = AgroPrimaryMid,
                                    trackColor = Color(0xFFF1F5F9),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sync Reminders Checklist
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Catatan Sinkronisasi", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                            Text("Daftar cek stok fisik atau order distributor", fontSize = 12.sp, color = AgroSlate500)
                        }
                        OutlinedButton(
                            onClick = onAddReminderClick,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Catatan", fontSize = 12.sp)
                        }
                    }

                    if (reminders.isEmpty()) {
                        Text("Belum ada catatan pengingat.", fontSize = 13.sp, color = AgroSlate500)
                    } else {
                        reminders.forEach { rem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .clickable { onToggleReminder(rem) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = rem.done,
                                    onCheckedChange = { onToggleReminder(rem) },
                                    colors = CheckboxDefaults.colors(checkedColor = AgroPrimary)
                                )
                                Text(
                                    rem.text,
                                    fontSize = 13.sp,
                                    color = if (rem.done) AgroSlate500 else AgroSlate900,
                                    textDecoration = if (rem.done) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus catatan", tint = AgroSlate500, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent 5 transactions
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("5 Mutasi Terbaru", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                        TextButton(onClick = onOpenAllTransactions) {
                            Text("Lihat Semua", fontWeight = FontWeight.Bold, color = AgroPrimary)
                        }
                    }

                    if (recentTransactions.isEmpty()) {
                        Text("Belum ada riwayat transaksi stok.", fontSize = 13.sp, color = AgroSlate500)
                    } else {
                        recentTransactions.forEach { trx ->
                            val isMasuk = trx.type == "MASUK"
                            val isOpname = trx.type == "OPNAME"
                            val badgeColor = when {
                                isOpname -> AgroAmber
                                isMasuk -> AgroEmerald
                                else -> AgroRed
                            }
                            val badgeBg = when {
                                isOpname -> AgroAmberBg
                                isMasuk -> AgroEmeraldBg
                                else -> AgroRedBg
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(badgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        when {
                                            isOpname -> Icons.Default.FactCheck
                                            isMasuk -> Icons.Default.ArrowDownward
                                            else -> Icons.Default.ArrowUpward
                                        },
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trx.productName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${AgroFormatters.formatDateTime(trx.timestamp)} · ${trx.note}", fontSize = 11.sp, color = AgroSlate500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                val sign = if (trx.qty > 0) "+" else ""
                                Text(
                                    "$sign${AgroFormatters.formatNumber(trx.qty)} ${trx.unit}",
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
