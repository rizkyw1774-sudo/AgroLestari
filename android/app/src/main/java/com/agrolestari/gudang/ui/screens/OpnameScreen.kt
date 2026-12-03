package com.agrolestari.gudang.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.agrolestari.gudang.ui.theme.AgroAmber
import com.agrolestari.gudang.ui.theme.AgroAmberBg
import com.agrolestari.gudang.ui.theme.AgroAmberBorder
import com.agrolestari.gudang.ui.theme.AgroEmerald
import com.agrolestari.gudang.ui.theme.AgroEmeraldBg
import com.agrolestari.gudang.ui.theme.AgroOutline
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroRedBg
import com.agrolestari.gudang.ui.theme.AgroSlate500
import com.agrolestari.gudang.ui.theme.AgroSlate700
import com.agrolestari.gudang.ui.theme.AgroSlate900
import com.agrolestari.gudang.util.AgroFormatters
import kotlin.math.roundToLong

@Composable
fun OpnameScreen(
    products: List<ProductEntity>,
    transactions: List<StockTransactionEntity>,
    onSubmitOpname: (productId: String, actualStock: Double, reason: String, note: String, onDone: () -> Unit) -> Unit
) {
    val reasons = remember {
        listOf(
            "Salah Hitung Awal",
            "Barang Rusak / Bocor",
            "Susut Alami",
            "Pesanan Belum Tercatat",
            "Barang Ketemu di Gudang"
        )
    }

    var selectedId by remember(products) { mutableStateOf(products.firstOrNull()?.id ?: "") }
    val selected = remember(products, selectedId) {
        products.find { it.id == selectedId } ?: products.firstOrNull()
    }
    var actualText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf(reasons.first()) }
    var note by remember { mutableStateOf("") }
    var showProductSheet by remember { mutableStateOf(false) }
    var showReasonSheet by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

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

    val opnameHistory = remember(transactions) {
        transactions.filter { it.type == "OPNAME" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Cek Fisik (Stok Opname)", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
                    Text(
                        "Samakan catatan sistem dengan jumlah fisik aktual yang ada di rak gudang.",
                        fontSize = 12.sp,
                        color = AgroSlate500
                    )

                    OutlinedButton(
                        onClick = { showProductSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pilih Barang", fontSize = 11.sp, color = AgroSlate500)
                            Text(
                                selected?.let { "${it.sku} · ${it.name}" } ?: "Pilih Barang…",
                                fontWeight = FontWeight.Bold,
                                color = AgroSlate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                    }

                    if (selected != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, AgroOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Stok Tercatat di Sistem", fontSize = 12.sp, color = AgroSlate700)
                                Text(
                                    "${AgroFormatters.formatNumber(selected.stock)} ${selected.unit}",
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgroSlate900
                                )
                            }
                        }

                        OutlinedTextField(
                            value = actualText,
                            onValueChange = { actualText = it },
                            label = { Text("Jumlah Fisik Aktual (${selected.unit}) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val diffBg = when {
                            diff > 0.0 -> AgroEmeraldBg
                            diff < 0.0 -> AgroRedBg
                            else -> Color(0xFFF1F5F9)
                        }
                        val diffColor = when {
                            diff > 0.0 -> AgroEmerald
                            diff < 0.0 -> AgroRed
                            else -> AgroSlate700
                        }
                        Surface(color = diffBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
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

                    OutlinedButton(
                        onClick = { showReasonSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text("Alasan: ", fontSize = 12.sp, color = AgroSlate500)
                            Text(reason, fontWeight = FontWeight.Bold, color = AgroSlate900)
                        }
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Tambahan (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = selected != null && actualVal != null && diff != 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroAmber),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showConfirm = true }
                    ) {
                        Text("Sesuaikan Stok Sekarang", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        item {
            Text("Riwayat Cek Fisik (${opnameHistory.size})", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = AgroSlate900)
        }

        if (opnameHistory.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AgroOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Belum ada riwayat penyesuaian opname.", fontSize = 13.sp, color = AgroSlate500, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(opnameHistory, key = { it.id }) { trx ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(trx.productName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(AgroFormatters.formatDateTime(trx.timestamp), fontSize = 11.sp, color = AgroSlate500)
                            Text(trx.note, fontSize = 12.sp, color = AgroSlate700)
                        }
                        Surface(color = AgroAmberBg, border = BorderStroke(1.dp, AgroAmberBorder), shape = RoundedCornerShape(8.dp)) {
                            val sign = if (trx.qty > 0) "+" else ""
                            Text(
                                "$sign${AgroFormatters.formatNumber(trx.qty)} ${trx.unit}",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = AgroAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                        onSubmitOpname(selected.id, actualVal, reason, note) {
                            note = ""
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
