package com.agrolestari.gudang.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.agrolestari.gudang.ui.theme.AgroOutline
import com.agrolestari.gudang.ui.theme.AgroPrimary
import com.agrolestari.gudang.ui.theme.AgroPrimaryContainer
import com.agrolestari.gudang.ui.theme.AgroPrimaryMid
import com.agrolestari.gudang.ui.theme.AgroRed
import com.agrolestari.gudang.ui.theme.AgroSlate500
import com.agrolestari.gudang.ui.theme.AgroSlate700
import com.agrolestari.gudang.ui.theme.AgroSlate900
import com.agrolestari.gudang.ui.viewmodel.AgroToastData
import com.agrolestari.gudang.ui.viewmodel.AgroToastType
import com.agrolestari.gudang.util.AgroFormatters
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object AgroMotionTokens {
    val SilkEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val QuarticOutEasing = Easing { t -> 1f - (1f - t).pow(4) }
    val PillSpring = spring<Dp>(dampingRatio = 0.80f, stiffness = 420f)
    val PopSpring = spring<Float>(dampingRatio = 0.62f, stiffness = 460f)
}

@Composable
fun AnimatedRupiahText(
    targetValue: Long,
    color: Color = AgroSlate900,
    fontSize: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    modifier: Modifier = Modifier
) {
    var fromValue by remember { mutableStateOf(0L) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(targetValue) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = AgroMotionTokens.QuarticOutEasing)
        )
        fromValue = targetValue
    }

    val currentVal = (fromValue + ((targetValue - fromValue) * progress.value)).roundToLong()
    Text(
        text = AgroFormatters.formatRupiah(currentVal),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun AnimatedCountText(
    targetValue: Int,
    suffix: String = "",
    color: Color = AgroSlate900,
    fontSize: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    modifier: Modifier = Modifier
) {
    var fromValue by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(targetValue) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = AgroMotionTokens.QuarticOutEasing)
        )
        fromValue = targetValue
    }

    val currentVal = (fromValue + ((targetValue - fromValue) * progress.value)).roundToInt()
    Text(
        text = if (suffix.isEmpty()) "$currentVal" else "$currentVal $suffix",
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun AnimatedSlidingPillTabs(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFFF1F5F9),
    pillColors: List<Color> = emptyList(),
    defaultPillColor: Color = Color.White,
    selectedTextColor: Color = AgroSlate900,
    unselectedTextColor: Color = AgroSlate500,
    height: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    fontSize: TextUnit = 13.sp
) {
    if (items.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val activePillColor by animateColorAsState(
        targetValue = pillColors.getOrElse(safeIndex) { defaultPillColor },
        animationSpec = tween(220, easing = AgroMotionTokens.SilkEasing),
        label = "pillColor"
    )

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        modifier = modifier.height(height)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / items.size
            val offsetX by animateDpAsState(
                targetValue = tabWidth * safeIndex,
                animationSpec = AgroMotionTokens.PillSpring,
                label = "pillOffsetX"
            )

            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(6.dp)),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.08f)
                    )
                    .clip(RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(6.dp)))
                    .background(activePillColor)
            )

            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                items.forEachIndexed { idx, label ->
                    val selected = idx == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) selectedTextColor else unselectedTextColor,
                        animationSpec = tween(180),
                        label = "tabTextColor"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(6.dp)))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = fontSize,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedProgressGauge(
    progress: Float,
    color: Color,
    trackColor: Color = Color(0xFFF1F5F9),
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 480, easing = AgroMotionTokens.SilkEasing),
        label = "gaugeProgress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun AnimatedToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = AgroPrimary
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) activeColor else Color(0xFFCBD5E1),
        animationSpec = tween(220, easing = AgroMotionTokens.SilkEasing),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 29.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(23.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun AnimatedCheckmarkCircle(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF10B981),
    bgColor: Color = Color(0xFFECFDF5)
) {
    val circleSweep = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        circleSweep.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = AgroMotionTokens.SilkEasing)
        )
        checkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = AgroMotionTokens.SilkEasing)
        )
    }

    Box(modifier = modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(64.dp)) {
            val strokePx = 3.5.dp.toPx()
            drawCircle(color = bgColor)
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * circleSweep.value,
                useCenter = false,
                topLeft = Offset(strokePx / 2, strokePx / 2),
                size = Size(size.width - strokePx, size.height - strokePx),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (checkProgress.value > 0f) {
                val p1 = Offset(size.width * 0.30f, size.height * 0.52f)
                val p2 = Offset(size.width * 0.44f, size.height * 0.66f)
                val p3 = Offset(size.width * 0.72f, size.height * 0.36f)
                val path = Path()
                path.moveTo(p1.x, p1.y)
                val t = checkProgress.value
                if (t <= 0.45f) {
                    val f = t / 0.45f
                    path.lineTo(p1.x + (p2.x - p1.x) * f, p1.y + (p2.y - p1.y) * f)
                } else {
                    path.lineTo(p2.x, p2.y)
                    val f = (t - 0.45f) / 0.55f
                    path.lineTo(p2.x + (p3.x - p2.x) * f, p2.y + (p3.y - p2.y) * f)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
fun AgroTopToastHost(
    toast: AgroToastData?,
    onDismiss: () -> Unit,
    onAction: (AgroToastData) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffsetY by remember(toast?.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(if (toast.actionLabel != null) 5500L else 3800L)
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = slideInVertically(
                initialOffsetY = { -it - 40 },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
            ) + fadeIn(tween(180)) + scaleIn(initialScale = 0.94f),
            exit = slideOutVertically(
                targetOffsetY = { -it - 40 },
                animationSpec = tween(180, easing = AgroMotionTokens.SilkEasing)
            ) + fadeOut(tween(150))
        ) {
            val active = toast ?: return@AnimatedVisibility
            val bgColor = when (active.type) {
                AgroToastType.SUCCESS -> AgroPrimary
                AgroToastType.ERROR -> AgroRed
                AgroToastType.WARNING -> Color(0xFFD97706)
            }
            val icon = when (active.type) {
                AgroToastType.SUCCESS -> Icons.Default.Check
                AgroToastType.ERROR -> Icons.Default.ErrorOutline
                AgroToastType.WARNING -> Icons.Default.WarningAmber
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .graphicsLayer { translationY = dragOffsetY.coerceAtMost(0f) }
                    .pointerInput(active.id) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY < -36f) onDismiss()
                                else dragOffsetY = 0f
                            },
                            onVerticalDrag = { _, dragAmount ->
                                dragOffsetY += dragAmount
                            }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            active.message,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!active.subtitle.isNullOrBlank()) {
                            Text(
                                active.subtitle,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!active.actionLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAction(active)
                                    onDismiss()
                                }
                        ) {
                            Text(
                                active.actionLabel,
                                color = bgColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Tutup notifikasi",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AgroDateTimeTrigger(
    timestamp: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = remember(timestamp) {
        val idLocale = Locale("id", "ID")
        val d = Date(timestamp)
        SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale).format(d)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AgroOutline),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Schedule,
                contentDescription = null,
                tint = AgroPrimary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Waktu", fontSize = 10.sp, color = AgroSlate500, fontWeight = FontWeight.SemiBold)
                Text(
                    label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AgroSlate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AgroDateTimeDialog(
    initialTimestamp: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val idLocale = remember { Locale("id", "ID") }
    val initCal = remember(initialTimestamp) {
        Calendar.getInstance().apply { timeInMillis = initialTimestamp }
    }
    var viewYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var selYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var selMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var selDay by remember { mutableIntStateOf(initCal.get(Calendar.DAY_OF_MONTH)) }
    var hour by remember { mutableIntStateOf(initCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(initCal.get(Calendar.MINUTE)) }

    fun applyQuickCalendar(cal: Calendar) {
        viewYear = cal.get(Calendar.YEAR)
        viewMonth = cal.get(Calendar.MONTH)
        selYear = cal.get(Calendar.YEAR)
        selMonth = cal.get(Calendar.MONTH)
        selDay = cal.get(Calendar.DAY_OF_MONTH)
        hour = cal.get(Calendar.HOUR_OF_DAY)
        minute = cal.get(Calendar.MINUTE)
    }

    val monthTitle = remember(viewYear, viewMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, viewYear)
            set(Calendar.MONTH, viewMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", idLocale).format(cal.time)
    }

    val cells = remember(viewYear, viewMonth) {
        buildMonthCells(viewYear, viewMonth)
    }

    val todayCal = remember { Calendar.getInstance() }
    val todayY = todayCal.get(Calendar.YEAR)
    val todayM = todayCal.get(Calendar.MONTH)
    val todayD = todayCal.get(Calendar.DAY_OF_MONTH)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Pilih Tanggal & Jam",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AgroSlate900
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = AgroSlate500)
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickPillChip("Sekarang") { applyQuickCalendar(Calendar.getInstance()) }
                    QuickPillChip("Pagi (08:00)") {
                        applyQuickCalendar(Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 8)
                            set(Calendar.MINUTE, 0)
                        })
                    }
                    QuickPillChip("Sore (16:00)") {
                        applyQuickCalendar(Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 16)
                            set(Calendar.MINUTE, 0)
                        })
                    }
                    QuickPillChip("Kemarin") {
                        applyQuickCalendar(Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, -1)
                        })
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, AgroOutline)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (viewMonth == 0) {
                                        viewMonth = 11
                                        viewYear--
                                    } else viewMonth--
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Bulan sebelumnya")
                            }
                            Text(monthTitle, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = AgroSlate900)
                            IconButton(
                                onClick = {
                                    if (viewMonth == 11) {
                                        viewMonth = 0
                                        viewYear++
                                    } else viewMonth++
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Bulan berikutnya")
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { wd ->
                                Text(
                                    wd,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AgroSlate500
                                )
                            }
                        }

                        cells.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                week.forEach { dayNum ->
                                    if (dayNum == null) {
                                        Spacer(Modifier.weight(1f).height(36.dp))
                                    } else {
                                        val isSelected = selYear == viewYear && selMonth == viewMonth && selDay == dayNum
                                        val isToday = todayY == viewYear && todayM == viewMonth && todayD == dayNum
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                                .padding(2.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        isSelected -> AgroPrimary
                                                        isToday -> AgroPrimaryContainer
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable {
                                                    selYear = viewYear
                                                    selMonth = viewMonth
                                                    selDay = dayNum
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "$dayNum",
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> Color.White
                                                    isToday -> AgroPrimary
                                                    else -> AgroSlate900
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, AgroOutline)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimeStepperUnit(
                                label = "Jam",
                                value = hour.toString().padStart(2, '0'),
                                onMinus = { hour = (hour + 23) % 24 },
                                onPlus = { hour = (hour + 1) % 24 }
                            )
                            Text(
                                ":",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AgroSlate700,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            TimeStepperUnit(
                                label = "Menit",
                                value = minute.toString().padStart(2, '0'),
                                onMinus = { minute = (minute + 55) % 60 },
                                onPlus = { minute = (minute + 5) % 60 }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            listOf(8 to 0, 12 to 0, 15 to 0, 17 to 0).forEach { (h, m) ->
                                val active = hour == h && minute == m
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) AgroPrimary else Color.White,
                                    border = BorderStroke(1.dp, if (active) AgroPrimary else AgroOutline),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            hour = h
                                            minute = m
                                        }
                                ) {
                                    Text(
                                        "${h.toString().padStart(2, '0')}:00",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (active) Color.White else AgroSlate700,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val out = Calendar.getInstance().apply {
                                set(Calendar.YEAR, selYear)
                                set(Calendar.MONTH, selMonth)
                                set(Calendar.DAY_OF_MONTH, selDay)
                                set(Calendar.HOUR_OF_DAY, hour)
                                set(Calendar.MINUTE, minute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onConfirm(out.timeInMillis)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("Terapkan Waktu", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeStepperUnit(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = AgroSlate500)
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline),
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onMinus() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Remove, contentDescription = "Kurangi $label", modifier = Modifier.size(16.dp))
                }
            }
            Text(
                value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = AgroSlate900,
                modifier = Modifier.width(34.dp),
                textAlign = TextAlign.Center
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AgroOutline),
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onPlus() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah $label", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun AgroDateRangeTrigger(
    startMillis: Long?,
    endMillis: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = remember(startMillis, endMillis) {
        val fmt = SimpleDateFormat("dd MMM", Locale("id", "ID"))
        when {
            startMillis == null && endMillis == null -> "Semua Tanggal"
            startMillis != null && endMillis != null -> "${fmt.format(Date(startMillis))} - ${fmt.format(Date(endMillis))}"
            startMillis != null -> "Mulai ${fmt.format(Date(startMillis))}"
            else -> "Sampai ${fmt.format(Date(endMillis!!))}"
        }
    }
    val active = startMillis != null || endMillis != null
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) AgroPrimaryContainer.copy(alpha = 0.45f) else Color.White,
        border = BorderStroke(1.dp, if (active) AgroPrimary else AgroOutline),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = if (active) AgroPrimary else AgroSlate500,
                modifier = Modifier.size(17.dp)
            )
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) AgroPrimary else AgroSlate700,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AgroDateRangeDialog(
    initialStart: Long?,
    initialEnd: Long?,
    txDayKeys: Set<String> = emptySet(),
    onConfirm: (Long?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val idLocale = remember { Locale("id", "ID") }
    val initCal = remember { Calendar.getInstance() }
    var viewYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var draftStart by remember { mutableStateOf(initialStart?.let { dayStartMillis(it) }) }
    var draftEnd by remember { mutableStateOf(initialEnd?.let { dayEndMillis(it) }) }

    val monthTitle = remember(viewYear, viewMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, viewYear)
            set(Calendar.MONTH, viewMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", idLocale).format(cal.time)
    }
    val cells = remember(viewYear, viewMonth) { buildMonthCells(viewYear, viewMonth) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 430.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Rentang Tanggal Riwayat",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AgroSlate900
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = AgroSlate500)
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickPillChip("Semua tanggal") { draftStart = null; draftEnd = null }
                    QuickPillChip("Hari ini") {
                        val t = System.currentTimeMillis()
                        draftStart = dayStartMillis(t)
                        draftEnd = dayEndMillis(t)
                    }
                    QuickPillChip("Kemarin") {
                        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.timeInMillis
                        draftStart = dayStartMillis(c)
                        draftEnd = dayEndMillis(c)
                    }
                    QuickPillChip("7 hari terakhir") {
                        val end = System.currentTimeMillis()
                        val start = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis
                        draftStart = dayStartMillis(start)
                        draftEnd = dayEndMillis(end)
                    }
                    QuickPillChip("30 hari terakhir") {
                        val end = System.currentTimeMillis()
                        val start = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -29) }.timeInMillis
                        draftStart = dayStartMillis(start)
                        draftEnd = dayEndMillis(end)
                    }
                    QuickPillChip("Bulan ini") {
                        val now = Calendar.getInstance()
                        val s = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
                        draftStart = dayStartMillis(s)
                        draftEnd = dayEndMillis(now.timeInMillis)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, AgroOutline)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (viewMonth == 0) {
                                        viewMonth = 11
                                        viewYear--
                                    } else viewMonth--
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Bulan sebelumnya")
                            }
                            Text(monthTitle, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = AgroSlate900)
                            IconButton(
                                onClick = {
                                    if (viewMonth == 11) {
                                        viewMonth = 0
                                        viewYear++
                                    } else viewMonth++
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Bulan berikutnya")
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { wd ->
                                Text(
                                    wd,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AgroSlate500
                                )
                            }
                        }

                        cells.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                week.forEach { dayNum ->
                                    if (dayNum == null) {
                                        Spacer(Modifier.weight(1f).height(40.dp))
                                    } else {
                                        val dayStart = dayStartOf(viewYear, viewMonth, dayNum)
                                        val dayEnd = dayEndOf(viewYear, viewMonth, dayNum)
                                        val isStart = draftStart != null && dayStart == draftStart
                                        val isEnd = draftEnd != null && dayEnd == draftEnd
                                        val inRange = draftStart != null && draftEnd != null && dayStart >= draftStart!! && dayEnd <= draftEnd!!
                                        val dayKey = "%04d-%02d-%02d".format(viewYear, viewMonth + 1, dayNum)
                                        val hasTx = dayKey in txDayKeys

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .padding(vertical = 2.dp, horizontal = 1.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        isStart || isEnd -> AgroPrimary
                                                        inRange -> AgroPrimaryContainer
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable {
                                                    if (draftStart == null || (draftStart != null && draftEnd != null && draftStart != draftEnd)) {
                                                        draftStart = dayStart
                                                        draftEnd = dayEnd
                                                    } else {
                                                        if (dayStart < draftStart!!) {
                                                            draftEnd = dayEndMillis(draftStart!!)
                                                            draftStart = dayStart
                                                        } else {
                                                            draftEnd = dayEnd
                                                        }
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    "$dayNum",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (isStart || isEnd || inRange) FontWeight.ExtraBold else FontWeight.Medium,
                                                    color = when {
                                                        isStart || isEnd -> Color.White
                                                        inRange -> AgroPrimary
                                                        else -> AgroSlate900
                                                    }
                                                )
                                                if (hasTx) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isStart || isEnd) Color(0xFFFDE68A) else Color(0xFFF59E0B))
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

                HorizontalDivider(color = AgroOutline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onConfirm(null, null)
                            onDismiss()
                        }
                    ) {
                        Text("Reset", fontWeight = FontWeight.Bold, color = AgroSlate700)
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onConfirm(draftStart, draftEnd)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AgroPrimary)
                    ) {
                        Text("Terapkan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPillChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF1F5F9),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = AgroSlate700,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

private fun buildMonthCells(year: Int, month: Int): List<Int?> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
    val offset = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = MutableList<Int?>(offset) { null }
    for (d in 1..maxDay) cells.add(d)
    while (cells.size % 7 != 0) cells.add(null)
    return cells
}

fun dayStartOf(year: Int, month: Int, day: Int): Long = Calendar.getInstance().apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, month)
    set(Calendar.DAY_OF_MONTH, day)
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun dayEndOf(year: Int, month: Int, day: Int): Long = Calendar.getInstance().apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, month)
    set(Calendar.DAY_OF_MONTH, day)
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
}.timeInMillis

fun dayStartMillis(ts: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ts
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun dayEndMillis(ts: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ts
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
}.timeInMillis
