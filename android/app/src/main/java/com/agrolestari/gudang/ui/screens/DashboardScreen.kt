package com.agrolestari.gudang.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
    val marginPct = if (totalRevenuePotential > 0L) {
        ((estimatedProfit.toDouble() / totalRevenuePotential.toDouble()) * 100.0).roundToLong()
    } else 0L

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 540.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isWide) 20.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 18.dp else 14.dp)
        ) {
            if (isWide) {
                // Tablet Landscape 2x2 KPI Cards Grid matching preview
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            KpiValuationCard(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                title = "TOTAL NILAI ASET (MODAL)",
                                value = AgroFormatters.formatRupiah(totalValuation),
                                valueColor = AgroSlate900,
                                subtitle = "Total modal barang yang ada di gudang"
                            )
                            KpiValuationCard(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                title = "PERKIRAAN OMSET (JIKA TERJUAL)",
                                value = AgroFormatters.formatRupiah(totalRevenuePotential),
                                valueColor = AgroPrimary,
                                subtitle = "Berdasarkan harga jual toko saat ini"
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            KpiValuationCard(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                title = "ESTIMASI LABA KOTOR",
                                value = AgroFormatters.formatRupiah(estimatedProfit),
                                valueColor = if (estimatedProfit < 0L) AgroRed else AgroEmerald,
                                subtitle = "Potensi margin $marginPct%"
                            )
                            KpiActiveSkuCard(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                totalSkus = products.size,
                                lowCount = lowStockList.size,
                                onOpenKatalogRestock = onOpenKatalogRestock
                            )
                        }
                    }
                }

                // Tablet Landscape 2-column Middle Section: Low Stock (Left 1.65f) + Category Breakdown (Right 1f)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1.65f)) {
                            LowStockAlertCard(
                                lowStockList = lowStockList,
                                onOpenKatalogRestock = onOpenKatalogRestock,
                                onQuickRestock = onQuickRestock,
                                maxItems = 6
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            CategoryBreakdownCard(
                                categoryBreakdown = categoryBreakdown,
                                totalValuation = totalValuation
                            )
                        }
                    }
                }

                // Tablet Landscape 2-column Bottom Section: Sync Reminders + Recent Transactions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SyncRemindersCard(
                                reminders = reminders,
                                onAddReminderClick = onAddReminderClick,
                                onToggleReminder = onToggleReminder,
                                onDeleteReminder = onDeleteReminder
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            RecentTransactionsCard(
                                recentTransactions = recentTransactions,
                                onOpenAllTransactions = onOpenAllTransactions
                            )
                        }
                    }
                }
            } else {
                // Compact Portrait Phone Layout
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiValuationCard(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                title = "TOTAL NILAI ASET",
                                value = AgroFormatters.formatRupiah(totalValuation),
                                valueColor = AgroSlate900,
                                subtitle = "Nilai modal di gudang"
                            )
                            KpiActiveSkuCard(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                totalSkus = products.size,
                                lowCount = lowStockList.size,
                                onOpenKatalogRestock = onOpenKatalogRestock
                            )
                        }
                        KpiValuationCard(
                            modifier = Modifier.fillMaxWidth(),
                            title = "PERKIRAAN OMSET PENJUALAN",
                            value = AgroFormatters.formatRupiah(totalRevenuePotential),
                            valueColor = AgroPrimary,
                            subtitle = "Estimasi laba kotor: ${AgroFormatters.formatRupiah(estimatedProfit)} ($marginPct%)"
                        )
                    }
                }

                item {
                    LowStockAlertCard(
                        lowStockList = lowStockList,
                        onOpenKatalogRestock = onOpenKatalogRestock,
                        onQuickRestock = onQuickRestock,
                        maxItems = 5
                    )
                }

                item {
                    CategoryBreakdownCard(
                        categoryBreakdown = categoryBreakdown,
                        totalValuation = totalValuation
                    )
                }

                item {
                    SyncRemindersCard(
                        reminders = reminders,
                        onAddReminderClick = onAddReminderClick,
                        onToggleReminder = onToggleReminder,
                        onDeleteReminder = onDeleteReminder
                    )
                }

                item {
                    RecentTransactionsCard(
                        recentTransactions = recentTransactions,
                        onOpenAllTransactions = onOpenAllTransactions
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiValuationCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    valueColor: Color,
    subtitle: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AgroSlate500,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    value,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                subtitle,
                fontSize = 12.sp,
                color = AgroSlate500,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KpiActiveSkuCard(
    modifier: Modifier = Modifier,
    totalSkus: Int,
    lowCount: Int,
    onOpenKatalogRestock: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "JENIS BARANG AKTIF",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AgroSlate500,
                    letterSpacing = 0.6.sp
                )
                Text(
                    "$totalSkus Jenis Barang",
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AgroSlate900,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(8.dp))
            if (lowCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AgroRedBg,
                    border = BorderStroke(1.dp, AgroRedBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenKatalogRestock() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = AgroRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "$lowCount Barang Perlu Restok",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgroRed
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AgroEmeraldBg,
                    border = BorderStroke(1.dp, AgroEmeraldBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AgroEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "Semua Stok Aman",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgroEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LowStockAlertCard(
    lowStockList: List<ProductEntity>,
    onOpenKatalogRestock: () -> Unit,
    onQuickRestock: (String) -> Unit,
    maxItems: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFFBEB))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = AgroAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Perhatian: Stok Menipis & Habis",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AgroSlate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lowStockList.isNotEmpty()) {
                    TextButton(
                        onClick = onOpenKatalogRestock,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "Lihat Semua →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgroPrimary
                        )
                    }
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))

            if (lowStockList.isEmpty()) {
                Text(
                    "Semua persediaan barang dalam kondisi aman di atas batas minimum.",
                    fontSize = 13.sp,
                    color = AgroSlate500,
                    modifier = Modifier.padding(20.dp)
                )
            } else {
                lowStockList.take(maxItems).forEachIndexed { idx, item ->
                    val isOut = item.stock <= 0.0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    item.sku,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AgroSlate500
                                )
                                Surface(
                                    color = if (isOut) AgroRedBg else AgroAmberBg,
                                    border = BorderStroke(1.dp, if (isOut) AgroRedBorder else AgroAmberBorder),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        if (isOut) "Habis" else "Menipis",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOut) AgroRed else AgroAmber,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                item.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AgroSlate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Sisa: ${AgroFormatters.formatNumber(item.stock)} ${item.unit} · Batas min: ${AgroFormatters.formatNumber(item.minStock)} ${item.unit}",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.5.sp,
                                color = if (isOut) AgroRed else AgroSlate500
                            )
                        }
                        Button(
                            onClick = { onQuickRestock(item.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restok", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (idx < lowStockList.take(maxItems).lastIndex) {
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    categoryBreakdown: List<CategoryBreakdown>,
    totalValuation: Long
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Layers,
                    contentDescription = null,
                    tint = AgroPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    "Sebaran Nilai per Kategori",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AgroSlate900
                )
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (categoryBreakdown.isEmpty()) {
                    Text("Belum ada data barang.", fontSize = 13.sp, color = AgroSlate500)
                } else {
                    val denom = maxOf(1L, totalValuation)
                    categoryBreakdown.forEach { cat ->
                        val ratio = (cat.totalValue.toFloat() / denom.toFloat()).coerceIn(0.02f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${cat.category} (${cat.count} brg)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AgroSlate700,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    AgroFormatters.formatRupiah(cat.totalValue),
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = AgroPrimaryMid,
                                trackColor = Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncRemindersCard(
    reminders: List<SyncReminderEntity>,
    onAddReminderClick: () -> Unit,
    onToggleReminder: (SyncReminderEntity) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AgroEmeraldBg.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        tint = AgroPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Catatan Sinkronisasi Toko Fisik & Online",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AgroSlate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onAddReminderClick,
                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("+ Pengingat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Hapus catatan",
                                    tint = AgroSlate500,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    recentTransactions: List<StockTransactionEntity>,
    onOpenAllTransactions: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "5 Mutasi Stok Terbaru",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AgroSlate900
                )
                TextButton(
                    onClick = onOpenAllTransactions,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        "Riwayat Lengkap →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AgroPrimary
                    )
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))
            if (recentTransactions.isEmpty()) {
                Text(
                    "Belum ada riwayat transaksi stok.",
                    fontSize = 13.sp,
                    color = AgroSlate500,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                recentTransactions.forEachIndexed { idx, trx ->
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
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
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
                            Text(
                                trx.productName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AgroSlate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${AgroFormatters.formatDateTime(trx.timestamp)} · ${trx.note}",
                                fontSize = 11.sp,
                                color = AgroSlate500,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val sign = if (trx.qty > 0) "+" else ""
                            Text(
                                "$sign${AgroFormatters.formatNumber(trx.qty)} ${trx.unit}",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = badgeColor
                            )
                            Text(
                                "Sisa: ${AgroFormatters.formatNumber(trx.newStock)}",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                color = AgroSlate500
                            )
                        }
                    }
                    if (idx < recentTransactions.lastIndex) {
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                    }
                }
            }
        }
    }
}
