package com.vanraj.ios26

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

val clockGlassStyleOptions = listOf(
    "waterdrop_frosted" to "Waterdrop+Frost",
    "waterdrop" to "Waterdrop",
    "frosted" to "Frosted",
    "crystal" to "Crystal",
    "prism" to "Prism",
    "solid" to "Solid"
)

@Composable
fun GlassDigitalClockText(
    timeText: String,
    lockState: LockCustomState,
    scaleMultiplier: Float = 1f
) {
    val clockFont = rememberIosClockFontForThickness(lockState.clockThickness)
    val fontSizeSp = (lockState.clockSizeSp.coerceIn(64f, 185f) * scaleMultiplier).sp
    val lineHeightSp = (lockState.clockSizeSp.coerceIn(64f, 185f) * 0.92f * scaleMultiplier).sp
    val extraBoldStrokePx = ((lockState.clockThickness - 0.55f).coerceAtLeast(0f) * 18f * scaleMultiplier)
    val stretchMod = Modifier.graphicsLayer {
        scaleX = lockState.clockScaleX.coerceIn(0.55f, 1.65f)
        scaleY = lockState.clockScaleY.coerceIn(0.60f, 2.20f)
    }

    Box(contentAlignment = Alignment.Center, modifier = stretchMod) {
        when (lockState.clockGlassStyle) {
            "waterdrop_frosted" -> {
                // Layer 1: Frosted blurred soft glow body
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(color = Color.White.copy(alpha = 0.42f)),
                    modifier = Modifier.blur((4.5f * scaleMultiplier).dp)
                )
                // Layer 2: Translucent liquid waterdrop fill
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.78f),
                                Color(0xFFE3F5FF).copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.58f)
                            )
                        ),
                        shadow = Shadow(Color.Black.copy(alpha = 0.22f), Offset(0f, 5f * scaleMultiplier), 12f * scaleMultiplier)
                    )
                )
                // Layer 3: Crisp liquid waterdrop rim + thickness boost
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.98f),
                                Color(0xFFC2ECFF).copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.90f)
                            )
                        ),
                        drawStyle = Stroke(width = (3.2f * scaleMultiplier + extraBoldStrokePx), join = StrokeJoin.Round)
                    )
                )
            }

            "waterdrop" -> {
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.82f),
                                Color.White.copy(alpha = 0.16f),
                                Color(0xFFD6F3FF).copy(alpha = 0.48f)
                            )
                        ),
                        shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 6f * scaleMultiplier), 14f * scaleMultiplier)
                    )
                )
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            listOf(Color.White, Color(0xFFB5EAFF).copy(alpha = 0.55f), Color.White)
                        ),
                        drawStyle = Stroke(width = (3.8f * scaleMultiplier + extraBoldStrokePx), join = StrokeJoin.Round)
                    )
                )
            }

            "frosted" -> {
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(color = Color.White.copy(alpha = 0.50f)),
                    modifier = Modifier.blur((6f * scaleMultiplier).dp)
                )
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        color = Color(0xFFF5F8FF).copy(alpha = 0.62f),
                        drawStyle = if (extraBoldStrokePx > 0.5f) Stroke(width = extraBoldStrokePx, join = StrokeJoin.Round) else null
                    )
                )
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(color = Color.White.copy(alpha = 0.66f))
                )
            }

            "crystal" -> {
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(color = Color.White.copy(alpha = 0.16f))
                )
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.35f), Color.White)),
                        drawStyle = Stroke(width = (4.2f * scaleMultiplier + extraBoldStrokePx), join = StrokeJoin.Round)
                    )
                )
            }

            "prism" -> {
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.80f),
                                Color(0xFF9BE7FF).copy(alpha = 0.62f),
                                Color(0xFFFFC1E3).copy(alpha = 0.64f),
                                Color(0xFFFFF1A8).copy(alpha = 0.72f)
                            )
                        )
                    )
                )
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.85f),
                        drawStyle = Stroke(width = (2.6f * scaleMultiplier + extraBoldStrokePx), join = StrokeJoin.Round)
                    )
                )
            }

            else -> {
                if (extraBoldStrokePx > 0.5f) {
                    Text(
                        text = timeText,
                        fontFamily = clockFont,
                        fontSize = fontSizeSp,
                        lineHeight = lineHeightSp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.94f),
                            drawStyle = Stroke(width = extraBoldStrokePx, join = StrokeJoin.Round)
                        )
                    )
                }
                Text(
                    text = timeText,
                    fontFamily = clockFont,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.95f),
                        shadow = Shadow(Color.Black.copy(alpha = 0.22f), Offset(0f, 4f * scaleMultiplier), 10f * scaleMultiplier)
                    )
                )
            }
        }
    }
}

@Composable
fun TallClockLockView(
    lockState: LockCustomState,
    depthSubjectBitmap: ImageBitmap?,
    onUpdateLockState: (LockCustomState) -> Unit,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCalc: () -> Unit,
    onOpenTimer: () -> Unit,
    onUnlock: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var customizing by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.savePickedWallpaper(context, uri)) {
            onUpdateLockState(lockState.copy(depthEffectEnabled = true, wallpaperVersion = lockState.wallpaperVersion + 1))
        }
    }

    val cutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.saveCustomDepthCutout(context, uri)) {
            onUpdateLockState(lockState.copy(depthEffectEnabled = true, wallpaperVersion = lockState.wallpaperVersion + 1))
        }
    }

    val unlockThresholdPx = with(density) { 125.dp.toPx() }
    val smoothOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "lockDragY"
    )
    val unlockProgress = (-smoothOffsetY / (unlockThresholdPx * 1.8f)).coerceIn(0f, 1f)

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            batteryPct = readBatteryLevel(context)
            delay(5_000L)
        }
    }

    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val topDate = remember(nowMillis) { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(dateObj) }
    val subDate = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(dateObj) }
    val hhmm = remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(dateObj) }
    val iosTextFont = rememberIosTextFont(semiBold = true)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = smoothOffsetY
                alpha = (1f - unlockProgress * 0.72f).coerceIn(0.2f, 1f)
                val sc = 1f - unlockProgress * 0.04f
                scaleX = sc; scaleY = sc
            }
            .pointerInput(customizing) {
                if (customizing) return@pointerInput
                detectTapGestures(onLongPress = { customizing = true })
            }
            .pointerInput(customizing) {
                if (customizing) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (-dragOffsetY > unlockThresholdPx) onUnlock()
                        dragOffsetY = 0f
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        if (dragOffsetY + dragAmount < 0f || dragOffsetY < 0f) {
                            change.consume()
                            dragOffsetY = (dragOffsetY + dragAmount).coerceAtMost(0f)
                        }
                    }
                )
            }
    ) {
        // Layer 1: Digital Watch (drawn BEHIND the foreground subject cutout!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = (24 + lockState.clockTopOffsetDp).dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = topDate,
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 18.sp,
                fontFamily = iosTextFont,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.28f), Offset(0f, 2f), 6f))
            )
            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (customizing) {
                            Modifier
                                .border(1.4.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 8.dp, vertical = 14.dp)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                GlassDigitalClockText(timeText = hhmm, lockState = lockState)

                if (customizing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.30f))
                            .border(2.dp, Color.White, CircleShape)
                            .pointerInput(lockState.clockScaleX, lockState.clockScaleY) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val newX = (lockState.clockScaleX + dragAmount.x / 260f).coerceIn(0.55f, 1.65f)
                                    val newY = (lockState.clockScaleY + dragAmount.y / 220f).coerceIn(0.60f, 2.20f)
                                    onUpdateLockState(lockState.copy(clockScaleX = newX, clockScaleY = newY))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⤢", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Layer 2: Real Subject Depth Overlay (person/object from wallpaper drawn ON TOP of the clock!)
        if (lockState.depthEffectEnabled && depthSubjectBitmap != null) {
            Image(
                bitmap = depthSubjectBitmap,
                contentDescription = "Depth Subject",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 3: Customize Sheet (only when long-pressed) + Bottom Widgets & Torch/Camera
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (customizing) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha, onClick = { customizing = false }) {
                        Text("Cancel", color = Color.White, fontSize = 12.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                    }
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = lockState.glassAlpha + 0.10f, borderAlpha = lockState.borderAlpha, onClick = { customizing = false }) {
                        Text("Done", color = Color.White, fontSize = 12.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp))
                    }
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }

            if (customizing) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    glassAlpha = (lockState.glassAlpha + 0.12f).coerceAtMost(0.50f),
                    borderAlpha = lockState.borderAlpha
                ) {
                    Column(
                        modifier = Modifier.heightIn(max = 330.dp).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Watch Glass Style", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            clockGlassStyleOptions.forEach { (id, label) ->
                                val sel = lockState.clockGlassStyle == id
                                Box(
                                    modifier = Modifier.clip(CircleShape)
                                        .background(if (sel) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.18f))
                                        .clickable { onUpdateLockState(lockState.copy(clockGlassStyle = id)) }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) { Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Depth Effect (Subject Over Clock)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Switch(lockState.depthEffectEnabled, { onUpdateLockState(lockState.copy(depthEffectEnabled = it)) })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier.weight(1f).clip(CircleShape).background(Color(0xFF0A84FF)).clickable { wallpaperPicker.launch("image/*") }.padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("Pick Wallpaper (Auto Depth)", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            Box(
                                modifier = Modifier.weight(1f).clip(CircleShape).background(Color.White.copy(0.22f)).clickable { cutoutPicker.launch("image/*") }.padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("Pick PNG Cutout", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        }
                        if (lockState.depthEffectEnabled) {
                            Text("Auto Depth Cutout Sensitivity: ${(lockState.depthSensitivity * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                            Slider(lockState.depthSensitivity, { onUpdateLockState(lockState.copy(depthSensitivity = it.coerceIn(0.05f, 1f))) }, valueRange = 0.05f..1f)
                        }

                        Text("Watch Thickness (Patari - Jadi): ${(lockState.clockThickness * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockThickness, { onUpdateLockState(lockState.copy(clockThickness = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                        Text("Watch Size (Nani - Moti): ${lockState.clockSizeSp.toInt()}sp", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockSizeSp, { onUpdateLockState(lockState.copy(clockSizeSp = it.coerceIn(64f, 185f))) }, valueRange = 64f..185f)
                        Text("Watch Height (Chapati - Lambi): ${"%.2f".format(lockState.clockScaleY)}x", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockScaleY, { onUpdateLockState(lockState.copy(clockScaleY = it.coerceIn(0.60f, 2.20f))) }, valueRange = 0.60f..2.20f)
                        Text("Watch Width (Patari - Pahori): ${"%.2f".format(lockState.clockScaleX)}x", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockScaleX, { onUpdateLockState(lockState.copy(clockScaleX = it.coerceIn(0.55f, 1.65f))) }, valueRange = 0.55f..1.65f)
                        Text("Watch Position: ${lockState.clockTopOffsetDp}dp", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockTopOffsetDp.toFloat(), { onUpdateLockState(lockState.copy(clockTopOffsetDp = it.toInt().coerceIn(0, 150))) }, valueRange = 0f..150f)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LockChipButton("Left: Torch", lockState.leftAction == "torch") {
                                onUpdateLockState(lockState.copy(leftAction = if (lockState.leftAction == "torch") "calc" else "torch"))
                            }
                            LockChipButton("Right: Camera", lockState.rightAction == "camera") {
                                onUpdateLockState(lockState.copy(rightAction = if (lockState.rightAction == "camera") "timer" else "camera"))
                            }
                            LockChipButton("Widgets", lockState.showWidgets) {
                                onUpdateLockState(lockState.copy(showWidgets = !lockState.showWidgets))
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Bottom Widgets + Torch/Camera ONLY (clean — no "Swipe up to unlock" bar!)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (lockState.showWidgets) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LiquidGlassSurface(Modifier.weight(1f).height(86.dp), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha) {
                            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                                Text("Mehsana • 23°", color = Color.White, fontSize = 14.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                                Text("Clear Sky • H:31° L:18°", color = Color.White.copy(0.84f), fontSize = 11.sp)
                            }
                        }
                        LiquidGlassSurface(Modifier.weight(1f).height(86.dp), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha) {
                            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                                Text(subDate, color = Color.White, fontSize = 14.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                                Text("Battery $batteryPct% • Ready", color = Color.White.copy(0.84f), fontSize = 11.sp)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LockActionCircle(iconForAction(lockState.leftAction), lockState.leftAction == "torch" && torchOn, lockState.glassAlpha, lockState.borderAlpha) {
                        triggerLockAction(lockState.leftAction, context, onToggleTorch, onOpenCalc, onOpenTimer)
                    }
                    LockActionCircle(iconForAction(lockState.rightAction), false, lockState.glassAlpha, lockState.borderAlpha) {
                        triggerLockAction(lockState.rightAction, context, onToggleTorch, onOpenCalc, onOpenTimer)
                    }
                }
            }
        }
    }
}

private fun iconForAction(action: String): ImageVector = when (action) {
    "torch" -> Icons.Rounded.FlashlightOn
    "calc" -> Icons.Rounded.Calculate
    "timer" -> Icons.Rounded.Timer
    else -> Icons.Rounded.CameraAlt
}

private fun triggerLockAction(action: String, context: android.content.Context, onToggleTorch: () -> Unit, onOpenCalc: () -> Unit, onOpenTimer: () -> Unit) {
    when (action) {
        "torch" -> onToggleTorch()
        "calc" -> onOpenCalc()
        "timer" -> onOpenTimer()
        else -> runCatching { context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

@Composable
private fun LockActionCircle(icon: ImageVector, active: Boolean, glassAlpha: Float, borderAlpha: Float, onClick: () -> Unit) {
    LiquidGlassSurface(Modifier.size(54.dp), 27.dp, glassAlpha, borderAlpha = borderAlpha, activeWhite = active, onClick = onClick) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (active) Color(0xFF0F172A) else Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun RowScope.LockChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.weight(1f).clip(CircleShape).background(if (selected) Color.White else Color.White.copy(alpha = 0.16f)).clickable(onClick = onClick).padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color(0xFF0F172A) else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
