package com.agrolestari.gudang.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrolestari.gudang.data.model.CategoryBreakdown
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
import com.agrolestari.gudang.ui.components.AnimatedCountText
import com.agrolestari.gudang.ui.components.AnimatedProgressGauge
import com.agrolestari.gudang.ui.components.AnimatedRupiahText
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
    val totalAssetCost = remember(products) {
        products.sumOf { (max(0.0, it.stock) * it.cost).roundToLong() }
    }
    val potentialRevenue = remember(products) {
        products.sumOf { (max(0.0, it.stock) * it.price).roundToLong() }
    }
    val estimatedProfit = potentialRevenue - totalAssetCost
    val marginPct = if (potentialRevenue > 0L) ((estimatedProfit.toDouble() / potentialRevenue) * 100.0).roundToLong() else 0L

    val lowStockList = remember(products) {
        products.filter { it.stock <= it.minStock }.sortedBy { it.stock }
    }

    val categoryBreakdown = remember(products) {
        val grouped = linkedMapOf<String, MutableList<ProductEntity>>()
        for (p in products) {
            grouped.getOrPut(p.category) { mutableListOf() }.add(p)
        }
        grouped.entries.map { (cat, list) ->
            CategoryBreakdown(
                category = cat,
                count = list.size,
                totalValue = list.sumOf { (max(0.0, it.stock) * it.cost).roundToLong() }
            )
        }.sortedByDescending { it.totalValue }
    }

    val recentTransactions = remember(transactions) { transactions.take(5) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth
        val kpiCols = when {
            widthDp >= 900.dp -> 4
            widthDp >= 520.dp -> 2
            else -> 1
        }
        val splitTwoCol = widthDp >= 820.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (widthDp >= 640.dp) 20.dp else 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val kpiCards: List<@Composable () -> Unit> = listOf(
                    {
                        KpiMetricCard(
                            label = "TOTAL NILAI ASET (MODAL)",
                            footer = "Total modal barang yang ada di gudang"
                        ) {
                            AnimatedRupiahText(
                                targetValue = totalAssetCost,
                                color = AgroSlate900,
                                fontSize = 23.sp
                            )
                        }
                    },
                    {
                        KpiMetricCard(
                            label = "PERKIRAAN OMSET (JIKA TERJUAL)",
                            footer = "Berdasarkan harga jual toko saat ini"
                        ) {
                            AnimatedRupiahText(
                                targetValue = potentialRevenue,
                                color = AgroPrimary,
                                fontSize = 23.sp
                            )
                        }
                    },
                    {
                        KpiMetricCard(
                            label = "ESTIMASI LABA KOTOR",
                            footer = "Potensi margin $marginPct%",
                            footerHighlight = true
                        ) {
                            AnimatedRupiahText(
                                targetValue = estimatedProfit,
                                color = AgroEmerald,
                                fontSize = 23.sp
                            )
                        }
                    },
                    {
                        KpiActiveItemsCard(
                            totalItems = products.size,
                            lowStockCount = lowStockList.size,
                            onOpenKatalogRestock = onOpenKatalogRestock
                        )
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    kpiCards.chunked(kpiCols).forEach { rowCards ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowCards.forEach { card ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    card()
                                }
                            }
                            repeat(kpiCols - rowCards.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item {
                if (splitTwoCol) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        LowStockAlertsCard(
                            lowStockList = lowStockList,
                            onOpenKatalogRestock = onOpenKatalogRestock,
                            onQuickRestock = onQuickRestock,
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                        )
                        CategoryBreakdownCard(
                            categoryBreakdown = categoryBreakdown,
                            totalAssetCost = totalAssetCost,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        LowStockAlertsCard(
                            lowStockList = lowStockList,
                            onOpenKatalogRestock = onOpenKatalogRestock,
                            onQuickRestock = onQuickRestock
                        )
                        CategoryBreakdownCard(
                            categoryBreakdown = categoryBreakdown,
                            totalAssetCost = totalAssetCost
                        )
                    }
                }
            }

            item {
                if (splitTwoCol) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        SyncNotesCard(
                            reminders = reminders,
                            onAddReminderClick = onAddReminderClick,
                            onToggleReminder = onToggleReminder,
                            onDeleteReminder = onDeleteReminder,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        RecentMutationsCard(
                            recentTransactions = recentTransactions,
                            onOpenAllTransactions = onOpenAllTransactions,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SyncNotesCard(
                            reminders = reminders,
                            onAddReminderClick = onAddReminderClick,
                            onToggleReminder = onToggleReminder,
                            onDeleteReminder = onDeleteReminder
                        )
                        RecentMutationsCard(
                            recentTransactions = recentTransactions,
                            onOpenAllTransactions = onOpenAllTransactions
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun KpiMetricCard(
    label: String,
    footer: String,
    footerHighlight: Boolean = false,
    valueContent: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = AgroSlate500,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                valueContent()
            }
            Text(
                footer,
                fontSize = 12.sp,
                fontWeight = if (footerHighlight) FontWeight.SemiBold else FontWeight.Normal,
                color = if (footerHighlight) AgroPrimary else AgroSlate500,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun KpiActiveItemsCard(
    totalItems: Int,
    lowStockCount: Int,
    onOpenKatalogRestock: () -> Unit
) {
    val (pressSrc, pressMod) = rememberSpringPress(0.97f)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "JENIS BARANG AKTIF",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = AgroSlate500,
                    maxLines = 2
                )
                AnimatedCountText(
                    targetValue = totalItems,
                    suffix = "Jenis Barang",
                    color = AgroSlate900,
                    fontSize = 23.sp
                )
            }
            if (lowStockCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AgroRedBg,
                    border = BorderStroke(1.dp, AgroRedBorder),
                    modifier = pressMod
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(interactionSource = pressSrc, indication = null) {
                            onOpenKatalogRestock()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                            "$lowStockCount Barang Perlu Restok",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgroRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = AgroEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        "Semua stok aman",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AgroEmerald
                    )
                }
            }
        }
    }
}

@Composable
private fun LowStockAlertsCard(
    lowStockList: List<ProductEntity>,
    onOpenKatalogRestock: () -> Unit,
    onQuickRestock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AgroAmberBg.copy(alpha = 0.55f))
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = AgroAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Perhatian: Stok Menipis & Habis",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = AgroSlate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onOpenKatalogRestock,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        "Lihat Semua →",
                        color = AgroPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))

            if (lowStockList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AgroEmeraldBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = AgroEmerald,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        "Semua Stok Gudang Aman",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = AgroSlate900
                    )
                    Text(
                        "Belum ada barang yang mencapai batas minimum.",
                        fontSize = 12.sp,
                        color = AgroSlate500
                    )
                }
            } else {
                val visible = lowStockList.take(15)
                visible.forEachIndexed { index, item ->
                    val isHabis = item.stock <= 0.0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    item.sku,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AgroSlate500
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isHabis) AgroRedBg else AgroAmberBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isHabis) AgroRedBorder else AgroAmberBorder
                                    )
                                ) {
                                    Text(
                                        if (isHabis) "Habis" else "Menipis",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHabis) AgroRed else AgroAmber,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                item.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = AgroSlate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Sisa: ${AgroFormatters.formatNumber(item.stock)} ${item.unit} · Batas min: ${AgroFormatters.formatNumber(item.minStock)} ${item.unit}",
                                fontSize = 12.sp,
                                color = if (isHabis) AgroRed else AgroSlate500,
                                fontWeight = if (isHabis) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }

                        val (btnSrc, btnMod) = rememberSpringPress()
                        Button(
                            onClick = { onQuickRestock(item.id) },
                            interactionSource = btnSrc,
                            modifier = btnMod.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                        ) {
                            Text(
                                "+ Restok",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (index != visible.lastIndex) {
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                    }
                }
                if (lowStockList.size > visible.size) {
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenKatalogRestock() }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "+${lowStockList.size - visible.size} barang lainnya perlu restok · Lihat Semua →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgroPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    categoryBreakdown: List<CategoryBreakdown>,
    totalAssetCost: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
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
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                    color = AgroSlate900
                )
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (categoryBreakdown.isEmpty()) {
                    Text(
                        "Belum ada data barang",
                        fontSize = 12.5.sp,
                        color = AgroSlate500
                    )
                } else {
                    categoryBreakdown.forEach { cb ->
                        val ratio = if (totalAssetCost > 0L) {
                            (cb.totalValue.toFloat() / totalAssetCost.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${cb.category} (${cb.count} brg)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AgroSlate700,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    AgroFormatters.formatRupiah(cb.totalValue),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                            }
                            AnimatedProgressGauge(
                                progress = ratio,
                                color = AgroPrimaryMid,
                                trackColor = Color(0xFFF1F5F9),
                                height = 10.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncNotesCard(
    reminders: List<SyncReminderEntity>,
    onAddReminderClick: () -> Unit,
    onToggleReminder: (SyncReminderEntity) -> Unit,
    onDeleteReminder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AgroEmeraldBg.copy(alpha = 0.55f))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        tint = AgroPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Catatan Sinkronisasi Toko Fisik & Online",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = AgroSlate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val (addSrc, addMod) = rememberSpringPress()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AgroPrimary,
                    modifier = addMod
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(interactionSource = addSrc, indication = null) {
                            onAddReminderClick()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "+ Pengingat",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))

            if (reminders.isEmpty()) {
                Text(
                    "Belum ada catatan pengingat sinkronisasi.",
                    fontSize = 12.5.sp,
                    color = AgroSlate500,
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    reminders.forEach { rem ->
                        val rowAlpha by animateFloatAsState(
                            targetValue = if (rem.done) 0.65f else 1f,
                            animationSpec = tween(200),
                            label = "remAlpha"
                        )
                        val boxScale by animateFloatAsState(
                            targetValue = if (rem.done) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
                            label = "remCheckScale"
                        )
                        val boxBg by animateColorAsState(
                            targetValue = if (rem.done) AgroPrimary else Color.White,
                            animationSpec = tween(180),
                            label = "remBoxBg"
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (rem.done) Color(0xFFF8FAFC) else Color.White,
                            border = BorderStroke(1.dp, AgroOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(rowAlpha)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleReminder(rem) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = boxScale
                                            scaleY = boxScale
                                        }
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(boxBg)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (rem.done) AgroPrimary else Color(0xFFCBD5E1),
                                            shape = RoundedCornerShape(6.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (rem.done) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                Text(
                                    rem.text,
                                    modifier = Modifier.weight(1f),
                                    fontSize = 13.5.sp,
                                    fontWeight = if (rem.done) FontWeight.Normal else FontWeight.Medium,
                                    color = if (rem.done) AgroSlate500 else AgroSlate900,
                                    textDecoration = if (rem.done) TextDecoration.LineThrough else TextDecoration.None
                                )

                                IconButton(
                                    onClick = { onDeleteReminder(rem.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Hapus catatan",
                                        tint = AgroSlate500,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentMutationsCard(
    recentTransactions: List<StockTransactionEntity>,
    onOpenAllTransactions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "5 Mutasi Stok Terbaru",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = AgroSlate900
                    )
                }
                TextButton(
                    onClick = onOpenAllTransactions,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        "Riwayat Lengkap →",
                        color = AgroPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))

            if (recentTransactions.isEmpty()) {
                Text(
                    "Belum ada mutasi stok.",
                    fontSize = 13.sp,
                    color = AgroSlate500,
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                recentTransactions.forEachIndexed { idx, trx ->
                    val isMasuk = trx.type == "MASUK"
                    val isOpname = trx.type == "OPNAME"
                    val badgeBg = when {
                        isOpname -> AgroAmberBg
                        isMasuk -> AgroEmeraldBg
                        else -> AgroRedBg
                    }
                    val badgeFg = when {
                        isOpname -> AgroAmber
                        isMasuk -> AgroEmerald
                        else -> AgroRed
                    }
                    val mutIcon = when {
                        isOpname -> Icons.Default.FactCheck
                        isMasuk -> Icons.Default.SouthWest
                        else -> Icons.Default.NorthEast
                    }
                    val signedText = if (trx.qty > 0) "+${AgroFormatters.formatNumber(trx.qty)}" else AgroFormatters.formatNumber(trx.qty)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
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
                                    mutIcon,
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    trx.productName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = AgroSlate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${AgroFormatters.formatDateTime(trx.timestamp)} · ${trx.note.ifBlank { "-" }}",
                                    fontSize = 11.5.sp,
                                    color = AgroSlate500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "$signedText ${trx.unit}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = badgeFg
                            )
                            Text(
                                "Sisa: ${AgroFormatters.formatNumber(trx.newStock)}",
                                fontSize = 11.sp,
                                color = AgroSlate500
                            )
                        }
                    }
                    if (idx != recentTransactions.lastIndex) {
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                    }
                }
            }
        }
    }
}
