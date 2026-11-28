package com.vanraj.ios26

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class IosWidgetType(val title: String) {
    WEATHER("Weather"),
    BATTERY("Battery"),
    CLOCK("Clock"),
    SUGGESTIONS("Siri Suggestions")
}

private val widgetColorSwatches = listOf(
    0x00000000L, 0xFF1C1C1EL, 0xFFFFFFFFL, 0xFFFF3B30L, 0xFFFF9500L, 0xFFFFCC00L, 0xFF34C759L,
    0xFF00C7BEL, 0xFF30B0C7L, 0xFF0A84FFL, 0xFF5856D6L, 0xFFAF52DEL, 0xFFFF2D55L, 0xFFA2845EL
)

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
    val clockFont = rememberIosClockFont()
    val clockNumFont = rememberIosNumberCornerFont()
    val iosMediumFont = rememberIosTextFont(semiBold = false)
    val iosSemiFont = rememberIosTextFont(semiBold = true)

    var showWeather by remember { mutableStateOf(true) }
    var showBattery by remember { mutableStateOf(true) }
    var showClock by remember { mutableStateOf(true) }
    var showSuggestions by remember { mutableStateOf(true) }
    var useAnalogClock by remember { mutableStateOf(false) }

    var openedWidget by remember { mutableStateOf<IosWidgetType?>(null) }
    var showEditGallery by remember { mutableStateOf(false) }

    LaunchedEffect(openedWidget, showEditGallery) {
        onWidgetModalChanged(openedWidget != null || showEditGallery)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val hhmm = remember(nowMillis) { SimpleDateFormat("H:mm", Locale.getDefault()).format(Date(nowMillis)) }
    val widgetTint = if (lockState.widgetTintArgb == 0L) Color.Transparent else Color(lockState.widgetTintArgb).copy(alpha = 0.28f)
    val iconSize = lockState.iconSizeDp.coerceIn(44f, 72f).dp
    val iconCorner = (lockState.iconSizeDp * 0.24f).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. iPhone Dark-Sky 6-Hour Weather Widget
        if (showWeather) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth().height(158.dp),
                cornerRadius = 28.dp,
                glassAlpha = lockState.glassAlpha,
                borderAlpha = lockState.borderAlpha,
                tintColor = widgetTint,
                onClick = { openedWidget = IosWidgetType.WEATHER }
            ) {
                IosWeatherHourlyContent(clockNumFont, iosSemiFont, iosMediumFont)
            }
        }

        // 2. Battery Ring (2x2) + Bezel-Tick Clock (2x2) matching video
        if (showBattery || showClock) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (showBattery) {
                    LiquidGlassSurface(
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        cornerRadius = 28.dp,
                        glassAlpha = lockState.glassAlpha,
                        borderAlpha = lockState.borderAlpha,
                        tintColor = widgetTint,
                        onClick = { openedWidget = IosWidgetType.BATTERY }
                    ) {
                        IosBatteryWidgetContent(batteryPct, clockNumFont)
                    }
                }
                if (showClock) {
                    LiquidGlassSurface(
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        cornerRadius = 28.dp,
                        glassAlpha = lockState.glassAlpha,
                        borderAlpha = lockState.borderAlpha,
                        tintColor = widgetTint,
                        onClick = { openedWidget = IosWidgetType.CLOCK }
                    ) {
                        if (useAnalogClock) {
                            IosAnalogClockContent(cal, clockNumFont)
                        } else {
                            IosBezelDigitalClockContent(hhmm, clockFont, iosSemiFont)
                        }
                    }
                }
            }
        }

        // 3. Clean 4x2 Siri Suggestions Card (uniform resizable squircle icons)
        if (showSuggestions && suggestions.isNotEmpty()) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                glassAlpha = lockState.glassAlpha,
                borderAlpha = lockState.borderAlpha,
                tintColor = widgetTint,
                onClick = { openedWidget = IosWidgetType.SUGGESTIONS }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    suggestions.take(8).chunked(4).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowApps.forEach { app ->
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(iconSize)
                                        .clip(RoundedCornerShape(iconCorner))
                                        .clickable { launchAppFromWidget(context, app.pkg) }
                                )
                            }
                            repeat(4 - rowApps.size) { Spacer(Modifier.size(iconSize)) }
                        }
                    }
                }
            }
        }

        // 4. Bottom "Edit" Pill
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            LiquidGlassSurface(
                cornerRadius = 22.dp,
                glassAlpha = lockState.glassAlpha + 0.04f,
                borderAlpha = lockState.borderAlpha,
                onClick = { showEditGallery = true }
            ) {
                Text(
                    text = "Edit",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = iosSemiFont,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
                )
            }
        }
    }

    // Video-style Spring-Animated Widget Customizer / Preview Modal
    if (openedWidget != null || showEditGallery) {
        Dialog(
            onDismissRequest = { openedWidget = null; showEditGallery = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val animScale = remember { Animatable(0.78f) }
            val animAlpha = remember { Animatable(0f) }
            LaunchedEffect(openedWidget, showEditGallery) {
                animScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
            }
            LaunchedEffect(openedWidget, showEditGallery) {
                animAlpha.animateTo(1f, spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMedium))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (lockState.wallpaperDimAlpha + 0.22f).coerceIn(0.18f, 0.65f) * animAlpha.value))
                    .clickable { openedWidget = null; showEditGallery = false }
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = animScale.value
                            scaleY = animScale.value
                            alpha = animAlpha.value
                        }
                        .pointerInput(Unit) {
                            var dragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragY = 0f },
                                onDragEnd = {
                                    if (dragY > 130f) { openedWidget = null; showEditGallery = false }
                                    dragY = 0f
                                },
                                onVerticalDrag = { _, amt -> if (amt > 0f) dragY += amt }
                            )
                        }
                        .clickable(enabled = false) {},
                    cornerRadius = 32.dp,
                    glassAlpha = (lockState.glassAlpha + 0.12f).coerceAtMost(0.48f),
                    borderAlpha = lockState.borderAlpha,
                    tintColor = widgetTint
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Live Preview of the opened Widget (matching video)
                        if (openedWidget != null) {
                            Box(
                                modifier = Modifier
                                    .size(if (openedWidget == IosWidgetType.WEATHER) 280.dp else 178.dp, 168.dp)
                                    .waterdropGlass(26.dp, lockState.glassAlpha + 0.04f, lockState.borderAlpha, lockState.waterdropIntensity, widgetTint)
                            ) {
                                when (openedWidget) {
                                    IosWidgetType.WEATHER -> IosWeatherHourlyContent(clockNumFont, iosSemiFont, iosMediumFont)
                                    IosWidgetType.BATTERY -> IosBatteryWidgetContent(batteryPct, clockNumFont)
                                    IosWidgetType.CLOCK -> if (useAnalogClock) IosAnalogClockContent(cal, clockNumFont) else IosBezelDigitalClockContent(hhmm, clockFont, iosSemiFont)
                                    IosWidgetType.SUGGESTIONS -> Row(
                                        modifier = Modifier.fillMaxSize().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceAround,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        suggestions.take(3).forEach { app ->
                                            Image(
                                                bitmap = app.icon, contentDescription = app.name, contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(iconSize).clip(RoundedCornerShape(iconCorner)).clickable {
                                                    openedWidget = null; launchAppFromWidget(context, app.pkg)
                                                }
                                            )
                                        }
                                    }
                                    null -> {}
                                }
                            }

                            if (openedWidget == IosWidgetType.CLOCK) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WidgetPillChip("Digital Bezel", !useAnalogClock) { useAnalogClock = false }
                                    WidgetPillChip("Analog Dial", useAnalogClock) { useAnalogClock = true }
                                }
                            }
                        } else {
                            Text("Edit Widgets", color = Color.White, fontSize = 18.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetPillChip("Weather", showWeather, Modifier.weight(1f)) { showWeather = !showWeather }
                                WidgetPillChip("Battery", showBattery, Modifier.weight(1f)) { showBattery = !showBattery }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetPillChip("Clock", showClock, Modifier.weight(1f)) { showClock = !showClock }
                                WidgetPillChip("Suggestions", showSuggestions, Modifier.weight(1f)) { showSuggestions = !showSuggestions }
                            }
                        }

                        // 2 Rows of iOS Color Swatches (matching video frame)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            widgetColorSwatches.chunked(7).forEach { rowColors ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    rowColors.forEach { argb ->
                                        val selected = lockState.widgetTintArgb == argb
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (argb == 0L) Color.White.copy(alpha = 0.25f) else Color(argb))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.65f),
                                                    shape = CircleShape
                                                )
                                                .clickable { onUpdateLockState(lockState.copy(widgetTintArgb = argb)) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (argb == 0L) Text("⊘", color = Color(0xFFFF3B30), fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Separate Blur Sliders for Widget vs Background + Waterdrop + Icon Size
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Widget Card Blur: ${lockState.widgetBlurDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.widgetBlurDp, { onUpdateLockState(lockState.copy(widgetBlurDp = it.coerceIn(0f, 36f))) }, valueRange = 0f..36f)
                            Text("Background Blur: ${lockState.backdropBlurDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.backdropBlurDp, { onUpdateLockState(lockState.copy(backdropBlurDp = it.coerceIn(0f, 40f))) }, valueRange = 0f..40f)
                            Text("Waterdrop Glass: ${(lockState.waterdropIntensity * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.waterdropIntensity, { onUpdateLockState(lockState.copy(waterdropIntensity = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                            Text("App Icon Size: ${lockState.iconSizeDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.iconSizeDp, { onUpdateLockState(lockState.copy(iconSizeDp = it.coerceIn(44f, 72f))) }, valueRange = 44f..72f)
                        }

                        // Full-width iOS Blue Done Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(23.dp))
                                .background(Color(0xFF0A84FF))
                                .clickable { openedWidget = null; showEditGallery = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Done", color = Color.White, fontSize = 16.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosWeatherHourlyContent(
    numberFont: androidx.compose.ui.text.font.FontFamily,
    semiFont: androidx.compose.ui.text.font.FontFamily,
    medFont: androidx.compose.ui.text.font.FontFamily
) {
    val hours = listOf("21" to "23°", "22" to "23°", "23" to "22°", "00" to "21°", "01" to "20°", "02" to "19°")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF151C28).copy(alpha = 0.86f), Color(0xFF1F2B3E).copy(alpha = 0.82f))))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column {
                Text("Mehsana", color = Color.White, fontSize = 15.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                Text("23°", color = Color.White, fontSize = 38.sp, fontFamily = numberFont, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("🌙", fontSize = 18.sp)
                Text("Few Clouds", color = Color.White, fontSize = 13.sp, fontFamily = semiFont, fontWeight = FontWeight.SemiBold)
                Text("H:31° L:18°", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, fontFamily = medFont)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            hours.forEach { (hr, temp) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(hr, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontFamily = medFont)
                    Text("🌙", fontSize = 13.sp)
                    Text(temp, color = Color.White, fontSize = 12.sp, fontFamily = semiFont, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun IosBatteryWidgetContent(batteryPct: Int, numberFont: androidx.compose.ui.text.font.FontFamily) {
    val ringColor = when {
        batteryPct <= 20 -> Color(0xFFFF453A)
        batteryPct <= 45 -> Color(0xFFFFD60A)
        else -> Color(0xFF34C759)
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = Color.White.copy(alpha = 0.22f), style = stroke)
                drawArc(color = ringColor, startAngle = -90f, sweepAngle = 360f * (batteryPct.coerceIn(0, 100) / 100f), useCenter = false, style = stroke)
            }
            Text("📱", fontSize = 18.sp)
        }
        Text(text = "$batteryPct%", color = Color.White, fontSize = 38.sp, fontFamily = numberFont, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun IosBezelDigitalClockContent(
    hhmm: String,
    clockFont: androidx.compose.ui.text.font.FontFamily,
    semiFont: androidx.compose.ui.text.font.FontFamily
) {
    Box(modifier = Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.44f
            val ry = size.height * 0.44f
            for (i in 0 until 48) {
                val angle = Math.toRadians((i * 7.5).toDouble())
                val c = cos(angle).toFloat()
                val s = sin(angle).toFloat()
                val edgeScale = 1f / maxOf(abs(c), abs(s)).coerceAtLeast(0.72f)
                val ox = cx + c * rx * edgeScale.coerceAtMost(1.04f)
                val oy = cy + s * ry * edgeScale.coerceAtMost(1.04f)
                val ix = cx + c * (rx * 0.87f) * edgeScale.coerceAtMost(1.04f)
                val iy = cy + s * (ry * 0.87f) * edgeScale.coerceAtMost(1.04f)
                val major = i % 4 == 0
                drawLine(
                    color = Color.White.copy(alpha = if (major) 0.78f else 0.34f),
                    start = Offset(ix, iy),
                    end = Offset(ox, oy),
                    strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("KOLKATA", color = Color.White.copy(alpha = 0.86f), fontSize = 11.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(text = hhmm, color = Color.White, fontSize = 48.sp, fontFamily = clockFont, fontWeight = FontWeight.Bold, lineHeight = 50.sp)
        }
    }
}

@Composable
private fun IosAnalogClockContent(cal: Calendar, numberFont: androidx.compose.ui.text.font.FontFamily) {
    val hour = cal.get(Calendar.HOUR); val minute = cal.get(Calendar.MINUTE); val second = cal.get(Calendar.SECOND)
    Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = Color.Black.copy(alpha = 0.28f), radius = radius, center = center)
            for (i in 0 until 60) {
                val rad = Math.toRadians((i * 6 - 90).toDouble())
                val isHr = i % 5 == 0
                drawLine(
                    color = Color.White.copy(alpha = if (isHr) 0.92f else 0.38f),
                    start = Offset(center.x + (cos(rad) * radius * if (isHr) 0.80f else 0.88f).toFloat(), center.y + (sin(rad) * radius * if (isHr) 0.80f else 0.88f).toFloat()),
                    end = Offset(center.x + (cos(rad) * radius * 0.94f).toFloat(), center.y + (sin(rad) * radius * 0.94f).toFloat()),
                    strokeWidth = if (isHr) 2.dp.toPx() else 1.dp.toPx(), cap = StrokeCap.Round
                )
            }
            val hrA = Math.toRadians(((hour + minute / 60.0) * 30.0 - 90.0))
            drawLine(Color.White, center, Offset(center.x + (cos(hrA) * radius * 0.48f).toFloat(), center.y + (sin(hrA) * radius * 0.48f).toFloat()), 4.dp.toPx(), StrokeCap.Round)
            val minA = Math.toRadians(((minute + second / 60.0) * 6.0 - 90.0))
            drawLine(Color.White, center, Offset(center.x + (cos(minA) * radius * 0.72f).toFloat(), center.y + (sin(minA) * radius * 0.72f).toFloat()), 3.dp.toPx(), StrokeCap.Round)
            val secA = Math.toRadians((second * 6.0 - 90.0))
            drawLine(Color(0xFFFF9500), center, Offset(center.x + (cos(secA) * radius * 0.82f).toFloat(), center.y + (sin(secA) * radius * 0.82f).toFloat()), 1.6.dp.toPx(), StrokeCap.Round)
            drawCircle(Color(0xFFFF9500), 3.5.dp.toPx(), center)
        }
        Text("12", color = Color.White, fontSize = 11.sp, fontFamily = numberFont, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp))
        Text("6", color = Color.White, fontSize = 11.sp, fontFamily = numberFont, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))
    }
}

@Composable
private fun WidgetPillChip(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Color(0xFF0A84FF).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun launchAppFromWidget(context: Context, pkg: String) {
    runCatching {
        context.packageManager.getLaunchIntentForPackage(pkg)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(it)
        }
    }
}
