package com.agrolestari.gudang

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agrolestari.gudang.data.model.AgroTab
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.ui.components.NotificationBottomSheet
import com.agrolestari.gudang.ui.components.ProductFormDialog
import com.agrolestari.gudang.ui.components.ReminderFormDialog
import com.agrolestari.gudang.ui.components.TransferBottomSheet
import com.agrolestari.gudang.ui.components.rememberSpringPress
import com.agrolestari.gudang.ui.screens.DashboardScreen
import com.agrolestari.gudang.ui.screens.KatalogScreen
import com.agrolestari.gudang.ui.screens.LaporanScreen
import com.agrolestari.gudang.ui.screens.OpnameScreen
import com.agrolestari.gudang.ui.screens.TransaksiScreen
import com.agrolestari.gudang.ui.theme.AgroBackground
import com.agrolestari.gudang.ui.theme.AgroLestariTheme
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroPrimaryContainer
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.viewmodel.AgroViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AgroLestariTheme {
                AgroLestariApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgroLestariApp(vm: AgroViewModel = viewModel()) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val products by vm.products.collectAsState()
    val transactions by vm.transactions.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val snapshots by vm.snapshots.collectAsState()
    val activeTab by vm.activeTab.collectAsState()
    val katalogSearch by vm.katalogSearch.collectAsState()
    val katalogCategory by vm.katalogCategory.collectAsState()
    val katalogStatus by vm.katalogStatus.collectAsState()
    val trxPreselectId by vm.trxPreselectId.collectAsState()
    val trxPreselectMode by vm.trxPreselectMode.collectAsState()
    val autoBackupOn by vm.autoBackupOn.collectAsState()
    val lastBackupTs by vm.lastBackupTs.collectAsState()
    val notifDeviceOn by vm.notifDeviceOn.collectAsState()
    val notifIntervalMin by vm.notifIntervalMin.collectAsState()
    val snoozeMap by vm.snoozeMap.collectAsState()
    val activeAlerts by vm.activeAlerts.collectAsState()

    var showProductForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showNotifSheet by remember { mutableStateOf(false) }
    var showTransferSheet by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.setDeviceNotifEnabled(granted)
        if (!granted) {
            vm.emitToast("Izin notifikasi ditolak di pengaturan perangkat")
        }
    }

    LaunchedEffect(Unit) {
        if (notifDeviceOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        vm.toastEvent.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val categories = remember(products) { vm.getAllCategories(products) }
    val units = remember(products) { vm.getAllUnits(products) }

    Scaffold(
        containerColor = AgroBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AgroPrimary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_agro_brand),
                            contentDescription = "Logo Agro Lestari",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column {
                            Text(
                                activeTab.label,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Gudang Agro Lestari · ${products.size} SKU Offline",
                                fontSize = 11.sp,
                                color = Color(0xFFBBF7D0),
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    val (trfSrc, trfMod) = rememberSpringPress()
                    IconButton(
                        onClick = { showTransferSheet = true },
                        interactionSource = trfSrc,
                        modifier = trfMod
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Transfer & Sinkron Kasir")
                    }
                    val (notifSrc, notifMod) = rememberSpringPress()
                    IconButton(
                        onClick = { showNotifSheet = true },
                        interactionSource = notifSrc,
                        modifier = notifMod
                    ) {
                        BadgedBox(
                            badge = {
                                if (activeAlerts.isNotEmpty()) {
                                    Badge(containerColor = AgroRed, contentColor = Color.White) {
                                        Text(
                                            "${activeAlerts.size}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "Pengingat Stok"
                            )
                        }
                    }
                    val (addSrc, addMod) = rememberSpringPress()
                    IconButton(
                        onClick = {
                            editingProduct = null
                            showProductForm = true
                        },
                        interactionSource = addSrc,
                        modifier = addMod
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah Barang Baru")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                AgroTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        AgroTab.DASHBOARD -> Icons.Default.Home
                        AgroTab.KATALOG -> Icons.Default.Inventory2
                        AgroTab.TRANSAKSI -> Icons.Default.SwapVert
                        AgroTab.OPNAME -> Icons.Default.FactCheck
                        AgroTab.LAPORAN -> Icons.Default.Assessment
                    }
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { vm.navigateTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.shortLabel) },
                        label = { Text(tab.shortLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AgroPrimary,
                            selectedTextColor = AgroPrimary,
                            indicatorColor = AgroPrimaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 28 })
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "tabTransition"
            ) { currentTab ->
                when (currentTab) {
                    AgroTab.DASHBOARD -> DashboardScreen(
                        products = products,
                        transactions = transactions,
                        reminders = reminders,
                        onOpenKatalogRestock = { vm.openKatalogRestock() },
                        onQuickRestock = { pid -> vm.openQuickTransaction(pid, "MASUK") },
                        onAddReminderClick = { showReminderDialog = true },
                        onToggleReminder = { vm.toggleReminder(it) },
                        onDeleteReminder = { vm.deleteReminder(it) },
                        onOpenAllTransactions = { vm.navigateTab(AgroTab.TRANSAKSI) }
                    )

                    AgroTab.KATALOG -> KatalogScreen(
                        products = products,
                        categories = categories,
                        searchQuery = katalogSearch,
                        selectedCategory = katalogCategory,
                        selectedStatus = katalogStatus,
                        onSearchChange = { vm.setKatalogSearch(it) },
                        onCategoryChange = { vm.setKatalogCategory(it) },
                        onStatusChange = { vm.setKatalogStatus(it) },
                        onResetFilters = { vm.resetKatalogFilters() },
                        onAddProduct = {
                            editingProduct = null
                            showProductForm = true
                        },
                        onEditProduct = { prod ->
                            editingProduct = prod
                            showProductForm = true
                        },
                        onDeleteProduct = { vm.deleteProduct(it) },
                        onQuickTransaction = { pid, mode -> vm.openQuickTransaction(pid, mode) }
                    )

                    AgroTab.TRANSAKSI -> TransaksiScreen(
                        products = products,
                        transactions = transactions,
                        preselectProductId = trxPreselectId,
                        preselectMode = trxPreselectMode,
                        onSubmitTransaction = { pid, mode, qty, ts, note, newCost, useAvg, newPrice, onSuccess ->
                            vm.submitTransaction(
                                productId = pid,
                                mode = mode,
                                qty = qty,
                                timestamp = ts,
                                note = note,
                                newCost = newCost,
                                useWeightedAverageCost = useAvg,
                                newPrice = newPrice,
                                onSuccess = onSuccess
                            )
                        }
                    )

                    AgroTab.OPNAME -> OpnameScreen(
                        products = products,
                        transactions = transactions,
                        onSubmitOpname = { pid, actual, reason, note, ts, onDone ->
                            vm.submitOpname(pid, actual, reason, note, ts, onDone)
                        }
                    )

                    AgroTab.LAPORAN -> LaporanScreen(
                        products = products,
                        transactions = transactions,
                        reminders = reminders,
                        snapshots = snapshots,
                        autoBackupOn = autoBackupOn,
                        lastBackupTs = lastBackupTs,
                        onToggleAutoBackup = { vm.setAutoBackupEnabled(it) },
                        onCreateSnapshotNow = { vm.createSnapshot("manual") },
                        onRestoreSnapshotJson = { vm.restoreFromJson(it) },
                        onMarkManualBackup = { vm.markManualBackupDone() },
                        onResetFactory = { vm.resetFactory() },
                        onToast = { vm.emitToast(it) }
                    )
                }
            }
        }
    }

    if (showProductForm) {
        ProductFormDialog(
            editing = editingProduct,
            products = products,
            categories = categories,
            units = units,
            onDismiss = { showProductForm = false },
            onSave = { sku, name, category, unit, cost, price, stock, minStock, location ->
                vm.saveProduct(
                    existingId = editingProduct?.id,
                    sku = sku,
                    name = name,
                    category = category,
                    unit = unit,
                    cost = cost,
                    price = price,
                    stock = stock,
                    minStock = minStock,
                    location = location
                )
            }
        )
    }

    if (showReminderDialog) {
        ReminderFormDialog(
            onDismiss = { showReminderDialog = false },
            onSave = { text, delayMin -> vm.addReminder(text, delayMin) }
        )
    }

    if (showNotifSheet) {
        NotificationBottomSheet(
            products = products,
            snoozeMap = snoozeMap,
            deviceNotifEnabled = notifDeviceOn,
            notifIntervalMin = notifIntervalMin,
            onToggleDeviceNotif = { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.setDeviceNotifEnabled(true)
                    }
                } else {
                    vm.setDeviceNotifEnabled(enabled)
                }
            },
            onChangeIntervalMin = { vm.setNotifIntervalMinutes(it) },
            onSendTestNotif = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    vm.sendTestDeviceNotification()
                }
            },
            onSnooze = { vm.snoozeProductAlert(it) },
            onUnsnooze = { vm.unsnoozeProductAlert(it) },
            onRestock = { pid -> vm.openQuickTransaction(pid, "MASUK") },
            onDismiss = { showNotifSheet = false }
        )
    }

    if (showTransferSheet) {
        TransferBottomSheet(
            products = products,
            transactions = transactions,
            onApplyBatchTransfer = { vm.applyBatchTransfer(it) },
            onUpsertBatchCatalog = { vm.upsertBatchCatalog(it) },
            onToast = { vm.emitToast(it) },
            onDismiss = { showTransferSheet = false }
        )
    }
}
