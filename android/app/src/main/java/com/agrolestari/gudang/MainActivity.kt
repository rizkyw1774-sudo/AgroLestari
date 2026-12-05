package com.agrolestari.gudang

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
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
import com.agrolestari.gudang.ui.theme.AgroOutline
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroPrimaryContainer
import com.agrolestari.gudang.ui.theme.AgroPrimaryMid
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroSlate500
import com.agrolestari.gudang.ui.theme.AgroSlate700
import com.agrolestari.gudang.ui.theme.AgroSlate900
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
    val view = LocalView.current
    val config = LocalConfiguration.current
    val isTabletLandscape = config.screenWidthDp >= 720
    val snackbarHostState = remember { SnackbarHostState() }

    SideEffect {
        val activity = view.context as? Activity
        if (activity != null) {
            WindowCompat.getInsetsController(activity.window, view)
                .isAppearanceLightStatusBars = isTabletLandscape
        }
    }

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
        contentWindowInsets = if (isTabletLandscape) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
        topBar = {
            if (isTabletLandscape) {
                Surface(
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_agro_brand),
                                    contentDescription = "Logo Agro Lestari",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column {
                                    Text(
                                        "Agro Lestari",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AgroSlate900,
                                        maxLines = 1
                                    )
                                    Text(
                                        "Manajemen Stok & Gudang Tani",
                                        fontSize = 12.sp,
                                        color = AgroSlate500,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val (notifSrc, notifMod) = rememberSpringPress()
                                BadgedBox(
                                    badge = {
                                        if (activeAlerts.isNotEmpty()) {
                                            Badge(containerColor = AgroRed, contentColor = Color.White) {
                                                Text(
                                                    if (activeAlerts.size > 99) "99+" else "${activeAlerts.size}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, AgroOutline),
                                        modifier = notifMod
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(
                                                interactionSource = notifSrc,
                                                indication = null
                                            ) { showNotifSheet = true }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Notifications,
                                                contentDescription = "Pengingat Stok",
                                                tint = AgroSlate700,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                val (trfSrc, trfMod) = rememberSpringPress()
                                OutlinedButton(
                                    onClick = { showTransferSheet = true },
                                    interactionSource = trfSrc,
                                    modifier = trfMod.height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AgroOutline),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        tint = AgroSlate700,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Transfer",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = AgroSlate900
                                    )
                                }

                                val (addSrc, addMod) = rememberSpringPress()
                                Button(
                                    onClick = {
                                        editingProduct = null
                                        showProductForm = true
                                    },
                                    interactionSource = addSrc,
                                    modifier = addMod.height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimaryMid),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tambah Barang", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }

                                val (trxSrc, trxMod) = rememberSpringPress()
                                Button(
                                    onClick = { vm.openQuickTransaction("", "KELUAR") },
                                    interactionSource = trxSrc,
                                    modifier = trxMod.height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Catat Mutasi", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                        HorizontalDivider(color = AgroOutline)
                    }
                }
            } else {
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
            }
        },
        bottomBar = {
            if (!isTabletLandscape) {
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
                            label = {
                                Text(
                                    tab.shortLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AgroPrimary,
                                selectedTextColor = AgroPrimary,
                                indicatorColor = AgroPrimaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (isTabletLandscape) Modifier.navigationBarsPadding() else Modifier)
        ) {
            if (isTabletLandscape) {
                Surface(
                    color = Color.White,
                    modifier = Modifier
                        .width(236.dp)
                        .fillMaxHeight()
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AgroTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val icon = when (tab) {
                                    AgroTab.DASHBOARD -> Icons.Default.Dashboard
                                    AgroTab.KATALOG -> Icons.Default.Inventory2
                                    AgroTab.TRANSAKSI -> Icons.Default.SwapHoriz
                                    AgroTab.OPNAME -> Icons.Default.FactCheck
                                    AgroTab.LAPORAN -> Icons.Default.Assessment
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) AgroPrimary else Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { vm.navigateTab(tab) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else AgroSlate700,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            tab.label,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (selected) Color.White else AgroSlate700,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        VerticalDivider(color = AgroOutline)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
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
