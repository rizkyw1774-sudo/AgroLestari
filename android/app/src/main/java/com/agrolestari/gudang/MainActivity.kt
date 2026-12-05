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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import com.agrolestari.gudang.ui.components.AgroMotionTokens
import com.agrolestari.gudang.ui.components.AgroTopToastHost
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
import com.agrolestari.gudang.ui.theme.AgroPrimaryMid
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroSlate500
import com.agrolestari.gudang.ui.theme.AgroSlate700
import com.agrolestari.gudang.ui.theme.AgroSlate900
import com.agrolestari.gudang.ui.viewmodel.AgroToastData
import com.agrolestari.gudang.ui.viewmodel.AgroToastType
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

@Composable
fun AgroLestariApp(vm: AgroViewModel = viewModel()) {
    val context = LocalContext.current
    val view = LocalView.current
    val config = LocalConfiguration.current
    val isWideNav = config.screenWidthDp >= 720
    val isDesktopHeader = config.screenWidthDp >= 600

    SideEffect {
        val activity = view.context as? Activity
        if (activity != null) {
            WindowCompat.getInsetsController(activity.window, view)
                .isAppearanceLightStatusBars = true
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
    var currentToast by remember { mutableStateOf<AgroToastData?>(null) }

    // Bell wobble animation triggered whenever alert count increases
    val bellRotation = remember { Animatable(0f) }
    var prevAlertCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeAlerts.size) {
        if (activeAlerts.size > prevAlertCount && activeAlerts.isNotEmpty()) {
            bellRotation.snapTo(0f)
            bellRotation.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 650
                    -14f at 80
                    14f at 160
                    -10f at 240
                    10f at 320
                    -5f at 420
                    4f at 520
                    0f at 650
                }
            )
        }
        prevAlertCount = activeAlerts.size
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.setDeviceNotifEnabled(granted)
        if (!granted) {
            vm.emitToast("Izin notifikasi ditolak di pengaturan perangkat", AgroToastType.WARNING)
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
        vm.toastEvent.collect { toast ->
            currentToast = toast
        }
    }

    val categories = remember(products) { vm.getAllCategories(products) }
    val units = remember(products) { vm.getAllUnits(products) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = AgroBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = if (isDesktopHeader) 20.dp else 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, AgroOutline),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_agro_brand_logo),
                                        contentDescription = "Logo Agro Lestari",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        "Agro Lestari",
                                        fontSize = if (isDesktopHeader) 18.sp else 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AgroSlate900,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Manajemen Stok & Gudang Tani",
                                        fontSize = 11.5.sp,
                                        color = AgroSlate500,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val (notifSrc, notifMod) = rememberSpringPress()
                                BadgedBox(
                                    badge = {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = activeAlerts.isNotEmpty(),
                                            enter = scaleIn(
                                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f)
                                            ) + fadeIn(tween(150)),
                                            exit = scaleOut(tween(140)) + fadeOut(tween(120))
                                        ) {
                                            Badge(containerColor = AgroRed, contentColor = Color.White) {
                                                Text(
                                                    if (activeAlerts.size > 99) "99+" else "${activeAlerts.size}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold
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
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .graphicsLayer {
                                                        rotationZ = bellRotation.value
                                                        transformOrigin = TransformOrigin(0.5f, 0.12f)
                                                    }
                                            )
                                        }
                                    }
                                }

                                val (trfSrc, trfMod) = rememberSpringPress()
                                if (isDesktopHeader) {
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
                                            tint = AgroPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Transfer",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = AgroPrimary
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, AgroOutline),
                                        modifier = trfMod
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(
                                                interactionSource = trfSrc,
                                                indication = null
                                            ) { showTransferSheet = true }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.SwapHoriz,
                                                contentDescription = "Transfer",
                                                tint = AgroPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                if (isDesktopHeader) {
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
                                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 0.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Tambah Barang", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }

                                val (trxSrc, trxMod) = rememberSpringPress()
                                Button(
                                    onClick = { vm.openQuickTransaction("", "KELUAR") },
                                    interactionSource = trxSrc,
                                    modifier = trxMod.height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                                    contentPadding = PaddingValues(
                                        horizontal = if (isDesktopHeader) 15.dp else 12.dp,
                                        vertical = 0.dp
                                    )
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (isDesktopHeader) "Catat Mutasi" else "Mutasi",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = AgroOutline)
                    }
                }
            },
            bottomBar = {
                if (!isWideNav) {
                    AgroBottomNavigationBar(
                        activeTab = activeTab,
                        onSelectTab = { vm.navigateTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (isWideNav) Modifier.navigationBarsPadding() else Modifier)
            ) {
                if (isWideNav) {
                    AgroDesktopSidebar(
                        activeTab = activeTab,
                        onSelectTab = { vm.navigateTab(it) }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 1280.dp)
                            .fillMaxSize()
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                (fadeIn(tween(240, easing = AgroMotionTokens.SilkEasing)) +
                                    slideInVertically(tween(260, easing = AgroMotionTokens.SilkEasing)) { it / 32 })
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
        }

        AgroTopToastHost(
            toast = currentToast,
            onDismiss = { currentToast = null },
            onAction = { toastData ->
                val pid = toastData.actionProductId
                if (!pid.isNullOrBlank()) {
                    vm.openQuickTransaction(pid, "MASUK")
                } else {
                    vm.openKatalogRestock()
                }
            }
        )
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

@Composable
private fun AgroDesktopSidebar(
    activeTab: AgroTab,
    onSelectTab: (AgroTab) -> Unit
) {
    val itemHeight = 50.dp
    val itemSpacing = 6.dp
    val selectedIdx = AgroTab.entries.indexOf(activeTab).coerceAtLeast(0)
    val pillY by animateDpAsState(
        targetValue = (itemHeight + itemSpacing) * selectedIdx,
        animationSpec = AgroMotionTokens.PillSpring,
        label = "sidebarPillY"
    )

    Surface(
        color = Color.White,
        modifier = Modifier
            .width(256.dp)
            .fillMaxHeight()
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset(y = pillY)
                        .fillMaxWidth()
                        .height(itemHeight)
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(14.dp),
                            ambientColor = AgroPrimary.copy(alpha = 0.16f),
                            spotColor = AgroPrimary.copy(alpha = 0.16f)
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(AgroPrimary)
                )

                Column(verticalArrangement = Arrangement.spacedBy(itemSpacing)) {
                    AgroTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val icon = when (tab) {
                            AgroTab.DASHBOARD -> Icons.Default.Dashboard
                            AgroTab.KATALOG -> Icons.Default.Inventory2
                            AgroTab.TRANSAKSI -> Icons.Default.SwapHoriz
                            AgroTab.OPNAME -> Icons.Default.FactCheck
                            AgroTab.LAPORAN -> Icons.Default.Assessment
                        }
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) Color.White else AgroSlate700,
                            animationSpec = tween(180),
                            label = "sidebarTextColor"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTab(tab) }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                tab.label,
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = contentColor,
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

@Composable
private fun AgroBottomNavigationBar(
    activeTab: AgroTab,
    onSelectTab: (AgroTab) -> Unit
) {
    val tabs = AgroTab.entries
    val selectedIdx = tabs.indexOf(activeTab).coerceAtLeast(0)

    Surface(
        color = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = AgroOutline)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp)
            ) {
                val cellWidth = maxWidth / tabs.size
                val pillWidth = 52.dp
                val pillOffsetX by animateDpAsState(
                    targetValue = (cellWidth * selectedIdx) + ((cellWidth - pillWidth) / 2f),
                    animationSpec = AgroMotionTokens.PillSpring,
                    label = "bottomNavPillX"
                )

                Box(
                    modifier = Modifier
                        .offset(x = pillOffsetX, y = 7.dp)
                        .width(pillWidth)
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFD1FAE5))
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val selected = activeTab == tab
                        val icon = when (tab) {
                            AgroTab.DASHBOARD -> Icons.Default.Home
                            AgroTab.KATALOG -> Icons.Default.Inventory2
                            AgroTab.TRANSAKSI -> Icons.Default.SwapVert
                            AgroTab.OPNAME -> Icons.Default.FactCheck
                            AgroTab.LAPORAN -> Icons.Default.Assessment
                        }
                        val tint by animateColorAsState(
                            targetValue = if (selected) AgroPrimary else AgroSlate500,
                            animationSpec = tween(180),
                            label = "bottomIconTint"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelectTab(tab) }
                                .padding(top = 7.dp, bottom = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier.height(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = tab.shortLabel,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Text(
                                tab.shortLabel,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
