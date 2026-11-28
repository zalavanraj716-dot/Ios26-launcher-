package com.vanraj.ios26

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class IosWidgetType(val title: String) {
    ANALOG_CLOCK("Clock"),
    BATTERY("Battery"),
    WEATHER("Weather"),
    CALENDAR("Calendar"),
    SUGGESTIONS("Siri Suggestions")
}

@Composable
private fun rememberApkAssetBitmap(keyword: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(context, keyword) {
        runCatching {
            val files = context.assets.list("ios_assets") ?: return@runCatching null
            val match = files.firstOrNull { it.lowercase().contains(keyword.lowercase()) }
                ?: return@runCatching null
            context.assets.open("ios_assets/$match").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
}

@Composable
fun IosTodayWidgetPage(
    timeStr: String,
    dateStr: String,
    batteryPct: Int,
    suggestions: List<HomeAppItem>,
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSearch: () -> Unit,
    onWidgetModalChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val clockNumFont = rememberIosNumberCornerFont()
    val iosMediumFont = rememberIosTextFont(semiBold = false)
    val iosSemiFont = rememberIosTextFont(semiBold = true)

    var showAnalog by remember { mutableStateOf(true) }
    var showBattery by remember { mutableStateOf(true) }
    var showWeather by remember { mutableStateOf(true) }
    var showCalendar by remember { mutableStateOf(true) }
    var showSuggestions by remember { mutableStateOf(true) }

    var openedWidget by remember { mutableStateOf<IosWidgetType?>(null) }
    var showWidgetGallery by remember { mutableStateOf(false) }

    LaunchedEffect(openedWidget, showWidgetGallery) {
        onWidgetModalChanged(openedWidget != null || showWidgetGallery)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val dayName = remember(nowMillis) { SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(nowMillis)).uppercase() }
    val dayNumber = remember(nowMillis) { SimpleDateFormat("d", Locale.getDefault()).format(Date(nowMillis)) }
    val monthYear = remember(nowMillis) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(nowMillis)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: Analog Clock + Battery Ring (APK style 2x2 widgets)
        if (showAnalog || showBattery) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showAnalog) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        cornerRadius = 26.dp,
                        glassAlpha = lockState.glassAlpha,
                        blurRadius = lockState.blurRadius,
                        borderAlpha = lockState.borderAlpha,
                        onClick = { openedWidget = IosWidgetType.ANALOG_CLOCK }
                    ) {
                        IosAnalogClockContent(cal = cal, numberFont = clockNumFont)
                    }
                }
                if (showBattery) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        cornerRadius = 26.dp,
                        glassAlpha = lockState.glassAlpha,
                        blurRadius = lockState.blurRadius,
                        borderAlpha = lockState.borderAlpha,
                        onClick = { openedWidget = IosWidgetType.BATTERY }
                    ) {
                        IosBatteryRingContent(
                            batteryPct = batteryPct,
                            numberFont = clockNumFont,
                            labelFont = iosSemiFont
                        )
                    }
                }
            }
        }

        // Row 2: Weather Wide Widget
        if (showWeather) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                cornerRadius = 26.dp,
                glassAlpha = lockState.glassAlpha,
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha,
                onClick = { openedWidget = IosWidgetType.WEATHER }
            ) {
                IosWeatherWidgetContent(
                    numberFont = clockNumFont,
                    semiFont = iosSemiFont,
                    medFont = iosMediumFont
                )
            }
        }

        // Row 3: Calendar + Quick Actions Card
        if (showCalendar) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(142.dp),
                    cornerRadius = 26.dp,
                    glassAlpha = lockState.glassAlpha,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha,
                    onClick = { openedWidget = IosWidgetType.CALENDAR }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dayName,
                            color = Color(0xFFFF453A),
                            fontSize = 11.sp,
                            fontFamily = iosSemiFont,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = dayNumber,
                            color = Color.White,
                            fontSize = 44.sp,
                            fontFamily = clockNumFont,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 44.sp
                        )
                        Text(
                            text = monthYear,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            fontFamily = iosMediumFont,
                            maxLines = 1
                        )
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(142.dp),
                    cornerRadius = 26.dp,
                    glassAlpha = lockState.glassAlpha,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha,
                    onClick = onOpenLockScreen
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "GUJARAT • IST",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 10.sp,
                            fontFamily = iosSemiFont,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = timeStr,
                            color = Color.White,
                            fontSize = 36.sp,
                            fontFamily = clockNumFont,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$dateStr • Lock",
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 11.sp,
                            fontFamily = iosMediumFont,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Row 4: App Suggestions Widget
        if (showSuggestions && suggestions.isNotEmpty()) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                glassAlpha = lockState.glassAlpha,
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha,
                onClick = { openedWidget = IosWidgetType.SUGGESTIONS }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SIRI SUGGESTIONS",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 11.sp,
                        fontFamily = iosSemiFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    suggestions.chunked(4).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rowApps.forEach { app ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { launchAppFromWidget(context, app.pkg) }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.name,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = app.name,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontFamily = iosMediumFont,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(4 - rowApps.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Bottom "+ Edit Widgets" Pill (opens iOS Widget Gallery with blurred backdrop)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassSurface(
                cornerRadius = 20.dp,
                glassAlpha = lockState.glassAlpha + 0.04f,
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha,
                onClick = { showWidgetGallery = true }
            ) {
                Text(
                    text = "+ Edit Widgets",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = iosSemiFont,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                )
            }
        }
    }

    // Opened Widget Modal OR Widget Gallery Sheet (both blur the screen + wallpaper behind)
    if (openedWidget != null || showWidgetGallery) {
        Dialog(
            onDismissRequest = {
                openedWidget = null
                showWidgetGallery = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (lockState.wallpaperDimAlpha + 0.16f).coerceIn(0.15f, 0.65f)))
                    .clickable {
                        openedWidget = null
                        showWidgetGallery = false
                    }
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var totalY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { totalY = 0f },
                                onDragEnd = {
                                    if (totalY > 140f) {
                                        openedWidget = null
                                        showWidgetGallery = false
                                    }
                                    totalY = 0f
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    if (dragAmount > 0f) totalY += dragAmount
                                }
                            )
                        }
                        .clickable(enabled = false) {},
                    cornerRadius = 30.dp,
                    glassAlpha = (lockState.glassAlpha + 0.08f).coerceAtMost(0.50f),
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = openedWidget?.title ?: "Widgets Gallery",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontFamily = iosSemiFont,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f))
                                    .clickable {
                                        openedWidget = null
                                        showWidgetGallery = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Done", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (openedWidget != null) {
                            // Expanded APK-style Widget Preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (openedWidget == IosWidgetType.ANALOG_CLOCK || openedWidget == IosWidgetType.BATTERY) 210.dp else 170.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                            ) {
                                when (openedWidget) {
                                    IosWidgetType.ANALOG_CLOCK -> IosAnalogClockContent(cal, clockNumFont)
                                    IosWidgetType.BATTERY -> IosBatteryRingContent(batteryPct, clockNumFont, iosSemiFont)
                                    IosWidgetType.WEATHER -> IosWeatherWidgetContent(clockNumFont, iosSemiFont, iosMediumFont, expanded = true)
                                    IosWidgetType.CALENDAR -> Column(
                                        modifier = Modifier.fillMaxSize().padding(18.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(dayName, color = Color(0xFFFF453A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text("$dayNumber $monthYear", color = Color.White, fontSize = 34.sp, fontFamily = clockNumFont, fontWeight = FontWeight.Bold)
                                        Text("No more events today", color = Color.White.copy(alpha = 0.80f), fontSize = 13.sp)
                                    }
                                    IosWidgetType.SUGGESTIONS -> Column(
                                        modifier = Modifier.fillMaxSize().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Tap any app to open", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                            suggestions.take(4).forEach { app ->
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = app.name,
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            openedWidget = null
                                                            launchAppFromWidget(context, app.pkg)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                    null -> {}
                                }
                            }
                        } else {
                            // Widget toggles (like APK LeftPageWidget picker)
                            Text("Show / Hide Widgets", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetToggleChip("Clock", showAnalog, Modifier.weight(1f)) { showAnalog = !showAnalog }
                                WidgetToggleChip("Battery", showBattery, Modifier.weight(1f)) { showBattery = !showBattery }
                                WidgetToggleChip("Weather", showWeather, Modifier.weight(1f)) { showWeather = !showWeather }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetToggleChip("Calendar", showCalendar, Modifier.weight(1f)) { showCalendar = !showCalendar }
                                WidgetToggleChip("Suggestions", showSuggestions, Modifier.weight(1f)) { showSuggestions = !showSuggestions }
                            }
                        }

                        // Live Adjustable Blur & Glass Controls inside every Widget view
                        Text("Widget Waterdrop Effect: ${(lockState.waterdropIntensity * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.waterdropIntensity,
                            onValueChange = { onUpdateLockState(lockState.copy(waterdropIntensity = it.coerceIn(0f, 1f))) },
                            valueRange = 0f..1f
                        )
                        Text("Widget Backdrop Blur: ${lockState.backdropBlurDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.backdropBlurDp,
                            onValueChange = { onUpdateLockState(lockState.copy(backdropBlurDp = it.coerceIn(0f, 40f))) },
                            valueRange = 0f..40f
                        )

                        Text("Widget Glass Transparency: ${(lockState.glassAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.glassAlpha,
                            onValueChange = { onUpdateLockState(lockState.copy(glassAlpha = it.coerceIn(0.06f, 0.45f))) },
                            valueRange = 0.06f..0.45f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IosAnalogClockContent(
    cal: Calendar,
    numberFont: androidx.compose.ui.text.font.FontFamily
) {
    val dialBitmap = rememberApkAssetBitmap("clock")
    val hour = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (dialBitmap != null) {
            Image(
                bitmap = dialBitmap,
                contentDescription = "Clock Dial",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            if (dialBitmap == null) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.30f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                for (i in 0 until 60) {
                    val angleRad = Math.toRadians((i * 6 - 90).toDouble())
                    val isHour = i % 5 == 0
                    val inner = radius * if (isHour) 0.80f else 0.88f
                    val outer = radius * 0.94f
                    drawLine(
                        color = Color.White.copy(alpha = if (isHour) 0.95f else 0.40f),
                        start = Offset(center.x + (cos(angleRad) * inner).toFloat(), center.y + (sin(angleRad) * inner).toFloat()),
                        end = Offset(center.x + (cos(angleRad) * outer).toFloat(), center.y + (sin(angleRad) * outer).toFloat()),
                        strokeWidth = if (isHour) 2.2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Hour hand
            val hourAngle = Math.toRadians(((hour + minute / 60.0) * 30.0 - 90.0))
            drawLine(
                color = Color.White,
                start = center,
                end = Offset(center.x + (cos(hourAngle) * radius * 0.48f).toFloat(), center.y + (sin(hourAngle) * radius * 0.48f).toFloat()),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Minute hand
            val minAngle = Math.toRadians(((minute + second / 60.0) * 6.0 - 90.0))
            drawLine(
                color = Color.White,
                start = center,
                end = Offset(center.x + (cos(minAngle) * radius * 0.72f).toFloat(), center.y + (sin(minAngle) * radius * 0.72f).toFloat()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // iOS Orange Second hand
            val secAngle = Math.toRadians((second * 6.0 - 90.0))
            drawLine(
                color = Color(0xFFFF9500),
                start = center,
                end = Offset(center.x + (cos(secAngle) * radius * 0.82f).toFloat(), center.y + (sin(secAngle) * radius * 0.82f).toFloat()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawCircle(color = Color(0xFFFF9500), radius = 3.5.dp.toPx(), center = center)
        }

        // Cardinal clock numbers (12, 3, 6, 9) using APK's NumberCorner.otf
        if (dialBitmap == null) {
            Text("12", color = Color.White, fontSize = 11.sp, fontFamily = numberFont, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp))
            Text("6", color = Color.White, fontSize = 11.sp, fontFamily = numberFont, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))
            Text("9", color = Color.White, fontSize = 11.sp, fontFamily = numberFont, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp))
            Text("3", color = Color.White, fontSize = 11.sp, fontFamily = numberFont, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp))
        }
    }
}

@Composable
private fun IosBatteryRingContent(
    batteryPct: Int,
    numberFont: androidx.compose.ui.text.font.FontFamily,
    labelFont: androidx.compose.ui.text.font.FontFamily
) {
    val ringColor = when {
        batteryPct <= 20 -> Color(0xFFFF453A)
        batteryPct <= 45 -> Color(0xFFFFD60A)
        else -> Color(0xFF30D158)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("BATTERY", color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp, fontFamily = labelFont, fontWeight = FontWeight.Bold)
        Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = Color.White.copy(alpha = 0.16f), style = stroke)
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * (batteryPct.coerceIn(0, 100) / 100f),
                    useCenter = false,
                    style = stroke
                )
            }
            Text(
                text = "$batteryPct%",
                color = Color.White,
                fontSize = 22.sp,
                fontFamily = numberFont,
                fontWeight = FontWeight.Bold
            )
        }
        Text("Galaxy A15", color = Color.White.copy(alpha = 0.80f), fontSize = 11.sp, fontFamily = labelFont)
    }
}

@Composable
private fun IosWeatherWidgetContent(
    numberFont: androidx.compose.ui.text.font.FontFamily,
    semiFont: androidx.compose.ui.text.font.FontFamily,
    medFont: androidx.compose.ui.text.font.FontFamily,
    expanded: Boolean = false
) {
    val weatherBitmap = rememberApkAssetBitmap("weather") ?: rememberApkAssetBitmap("sun")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1D4E89).copy(alpha = 0.42f), Color(0xFF0B2545).copy(alpha = 0.35f))
                )
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text("Mehsana", color = Color.White, fontSize = 16.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                Text("22°", color = Color.White, fontSize = 42.sp, fontFamily = numberFont, fontWeight = FontWeight.Bold, lineHeight = 44.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                if (weatherBitmap != null) {
                    Image(bitmap = weatherBitmap, contentDescription = null, modifier = Modifier.size(30.dp))
                } else {
                    Text("☀️", fontSize = 22.sp)
                }
                Text("Clear Sky", color = Color.White, fontSize = 13.sp, fontFamily = semiFont, fontWeight = FontWeight.SemiBold)
                Text("H:30°  L:17°", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, fontFamily = medFont)
            }
        }

        if (expanded) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Now" to "22°", "8PM" to "21°", "9PM" to "20°", "10PM" to "19°", "11PM" to "18°").forEach { (h, t) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(h, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                        Text("🌙", fontSize = 14.sp)
                        Text(t, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetToggleChip(label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) Color(0xFF0A84FF).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun launchAppFromWidget(context: Context, pkg: String) {
    runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
