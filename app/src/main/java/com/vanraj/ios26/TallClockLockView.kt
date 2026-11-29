package com.vanraj.ios26

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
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
    "waterdrop_frosted" to "iOS 26 Glass",
    "waterdrop" to "Clear Glass",
    "frosted" to "Frosted",
    "crystal" to "Crystal Rim",
    "prism" to "Prism",
    "solid" to "Solid"
)

private val lockClockSwatches = listOf(
    0x00FFFFFFL,
    0xFFFFFFFFL,
    0xFF7CE8FFL,
    0xFF8CC8FFL,
    0xFFD4C2FFL,
    0xFFF4B6FFL,
    0xFFFFB5A7L,
    0xFFFFE58FL,
    0xFF9BF6B0L
)

@Composable
fun GlassDigitalClockText(
    timeText: String,
    lockState: LockCustomState,
    scaleMultiplier: Float = 1f
) {
    val thick = lockState.clockThickness.coerceIn(0f, 1f)
    val clockFont = rememberIosClockFontByStyle(lockState.clockFontIndex, thick)
    val dynamicWeight = FontWeight((200 + (thick * 700f).toInt()).coerceIn(200, 900))
    val fontSizeSp = (lockState.clockSizeSp.coerceIn(64f, 185f) * scaleMultiplier).sp
    val lineHeightSp = (lockState.clockSizeSp.coerceIn(64f, 185f) * 0.94f * scaleMultiplier).sp

    // Clean sleek thin specular glass rim (matching Image 2: 11:57 — NO bloated heavy border!)
    val borderStrokePx = (lockState.clockBorderWidth.coerceIn(0f, 4.5f) * 1.15f * scaleMultiplier)
    val glow = lockState.clockBorderGlow.coerceIn(0f, 1f)
    val extraBoldPx = ((thick - 0.60f).coerceAtLeast(0f) * 11f * scaleMultiplier)

    val tint = if (lockState.clockColorArgb == 0x00FFFFFFL) Color.White else Color(lockState.clockColorArgb)
    val op = lockState.clockOpacity.coerceIn(0.08f, 1f)
    val isSolid = !lockState.clockGlassMode || lockState.clockGlassStyle == "solid"

    val stretchMod = Modifier.graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 0f)
        scaleX = lockState.clockScaleX.coerceIn(0.45f, 1.80f)
        scaleY = lockState.clockScaleY.coerceIn(0.50f, 2.50f)
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = stretchMod) {
        // 1. Subtle Optical Edge Glow (clean soft specular sheen, never a thick muddy cloud)
        if (glow > 0.04f && borderStrokePx > 0.1f) {
            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    color = Color.White.copy(alpha = (0.34f * glow).coerceIn(0f, 0.42f)),
                    drawStyle = Stroke(width = (borderStrokePx * 2.0f + 1.2f * scaleMultiplier), join = StrokeJoin.Round)
                ),
                modifier = Modifier.blur((3.2f * glow * scaleMultiplier).coerceAtLeast(0.8f).dp)
            )
        }

        if (isSolid) {
            if (extraBoldPx > 0.4f) {
                Text(
                    text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                    fontSize = fontSizeSp, lineHeight = lineHeightSp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                    style = TextStyle(
                        color = tint.copy(alpha = op),
                        drawStyle = Stroke(width = extraBoldPx, join = StrokeJoin.Round)
                    )
                )
            }
            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    color = tint.copy(alpha = op),
                    shadow = Shadow(Color.Black.copy(alpha = 0.20f), Offset(0f, 3f * scaleMultiplier), 8f * scaleMultiplier)
                )
            )
        } else {
            // Optional gentle frosted mist inside digits
            if (lockState.clockGlassStyle == "frosted") {
                Text(
                    text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                    fontSize = fontSizeSp, lineHeight = lineHeightSp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                    style = TextStyle(color = tint.copy(alpha = (0.32f * op).coerceIn(0.04f, 0.38f))),
                    modifier = Modifier.blur((4.5f * scaleMultiplier).dp)
                )
            }

            // Authentic iOS 26 Liquid Glass Translucent Fill (clear middle + bright refracted top/bottom caustic like 11:57!)
            val fillBrush = when (lockState.clockGlassStyle) {
                "prism" -> Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.65f * op),
                        Color(0xFF9BE7FF).copy(alpha = 0.48f * op),
                        Color(0xFFFFC1E3).copy(alpha = 0.50f * op),
                        Color(0xFFFFF1A8).copy(alpha = 0.60f * op)
                    )
                )
                "crystal" -> Brush.verticalGradient(
                    listOf(
                        tint.copy(alpha = 0.24f * op),
                        tint.copy(alpha = 0.06f * op),
                        tint.copy(alpha = 0.30f * op)
                    )
                )
                else -> Brush.verticalGradient(
                    listOf(
                        tint.copy(alpha = (0.52f * op).coerceIn(0.05f, 0.68f)),
                        tint.copy(alpha = (0.18f * op).coerceIn(0.03f, 0.34f)),
                        tint.copy(alpha = (0.28f * op).coerceIn(0.04f, 0.44f)),
                        Color.White.copy(alpha = (0.64f * op).coerceIn(0.08f, 0.78f))
                    )
                )
            }

            if (extraBoldPx > 0.4f) {
                Text(
                    text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                    fontSize = fontSizeSp, lineHeight = lineHeightSp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = fillBrush,
                        drawStyle = Stroke(width = extraBoldPx, join = StrokeJoin.Round)
                    )
                )
            }

            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    brush = fillBrush,
                    shadow = Shadow(Color.Black.copy(alpha = 0.16f), Offset(0f, 3f * scaleMultiplier), 9f * scaleMultiplier)
                )
            )
        }

        // 2. Razor-Thin Specular Glass Rim (1.3px–4.5px crisp edge matching 11:57!)
        if (borderStrokePx > 0.1f) {
            val rimAlpha = (0.35f + 0.62f * glow).coerceIn(0f, 0.98f)
            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = rimAlpha),
                            tint.copy(alpha = (rimAlpha * 0.38f).coerceIn(0f, 0.65f)),
                            Color.White.copy(alpha = (rimAlpha * 0.96f).coerceIn(0f, 1f))
                        )
                    ),
                    drawStyle = Stroke(width = borderStrokePx, join = StrokeJoin.Round)
                )
            )
        }
    }
}

@Composable
fun TallClockLockView(
    lockState: LockCustomState,
    depthSubjectBitmap: ImageBitmap?,
    onUpdateLockState: (LockCustomState) -> Unit,
    onRequestPickWallpaper: (WallpaperTarget) -> Unit = {},
    onUnlockProgressChanged: (Float) -> Unit = {},
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCalc: () -> Unit,
    onOpenTimer: () -> Unit,
    onUnlock: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val currentState by rememberUpdatedState(lockState)
    val currentUpdate by rememberUpdatedState(onUpdateLockState)

    var customizing by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showDepthPopup by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val cutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.saveCustomDepthCutout(context, uri)) {
            currentUpdate(
                currentState.copy(
                    depthEffectEnabled = true,
                    lockWallpaperVersion = currentState.lockWallpaperVersion + 1
                )
            )
        }
    }

    val unlockThresholdPx = with(density) { 115.dp.toPx() }
    val smoothOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow * lockState.animationSpeed),
        label = "lockDragY"
    )
    val unlockProgress = (-smoothOffsetY / (unlockThresholdPx * 1.65f)).coerceIn(0f, 1f)
    LaunchedEffect(unlockProgress) { onUnlockProgressChanged(unlockProgress) }
    DisposableEffect(Unit) { onDispose { onUnlockProgressChanged(0f) } }

    val topElementsAlpha = (1f - unlockProgress * 1.15f).coerceIn(0f, 1f)
    val bottomIconsAlpha = (1f - unlockProgress * 1.35f).coerceIn(0f, 1f)

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            batteryPct = readBatteryLevel(context)
            delay(5_000L)
        }
    }

    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val topDate = remember(nowMillis) { SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(dateObj) }
    val subDate = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(dateObj) }
    val hhmm = remember(nowMillis) { SimpleDateFormat("H:mm", Locale.getDefault()).format(dateObj) }
    val iosTextFont = rememberIosTextFont(semiBold = true)

    val clockTopDp = (if (customizing) 50 else 20) + lockState.clockTopOffsetDp.coerceIn(-10, 320)
    val visualClockHeightDp = (lockState.clockSizeSp.coerceIn(64f, 185f) * 0.94f * lockState.clockScaleY.coerceIn(0.50f, 2.50f)).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(customizing) {
                if (customizing) return@pointerInput
                detectTapGestures(
                    onDoubleTap = { customizing = true },
                    onLongPress = { customizing = true }
                )
            }
            .pointerInput(customizing) {
                if (customizing) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = { if (-dragOffsetY > unlockThresholdPx) onUnlock(); dragOffsetY = 0f },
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
        // LAYER 1: Date + Digital Watch (BEHIND stationary subject cutout; glides UP on swipe!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .graphicsLayer {
                    translationY = smoothOffsetY * 1.18f
                    alpha = topElementsAlpha
                }
                .padding(top = clockTopDp.dp, start = 14.dp, end = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = topDate,
                color = Color.White.copy(alpha = 0.96f),
                fontSize = 18.sp,
                fontFamily = iosTextFont,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 2f), 6f))
            )
            Spacer(Modifier.height(4.dp))
            GlassDigitalClockText(timeText = hhmm, lockState = lockState)
        }

        // LAYER 2: 100% STATIONARY HD AI Subject Depth Cutout (NEVER moves away from wallpaper!)
        if (lockState.depthEffectEnabled && depthSubjectBitmap != null) {
            Image(
                bitmap = depthSubjectBitmap,
                contentDescription = "Depth Subject",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (1f - unlockProgress * 1.05f).coerceIn(0f, 1f)
                    }
            )
        }

        // LAYER 3A: Interactive Clock Frame + Curved Bottom-Right Stretch Handle
        if (customizing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = (clockTopDp + 24).dp, start = 20.dp, end = 20.dp)
                    .height(visualClockHeightDp.coerceIn(72.dp, 420.dp))
                    .border(1.4.dp, Color.White.copy(alpha = 0.80f), RoundedCornerShape(24.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val nextTop = (currentState.clockTopOffsetDp + (dragAmount.y / density.density).toInt()).coerceIn(-10, 320)
                            currentUpdate(currentState.copy(clockTopOffsetDp = nextTop))
                        }
                    }
                    .clickable { showFontSheet = !showFontSheet; showDepthPopup = false }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 8.dp, y = 8.dp)
                        .size(46.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nx = (currentState.clockScaleX + dragAmount.x / 230f).coerceIn(0.45f, 1.80f)
                                val ny = (currentState.clockScaleY + dragAmount.y / 170f).coerceIn(0.50f, 2.50f)
                                currentUpdate(currentState.copy(clockScaleX = nx, clockScaleY = ny))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(32.dp)) {
                        drawArc(
                            color = Color.White,
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = false,
                            style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        // LAYER 3B: Top Bar, Customize Controls, Widgets (glide UP) & Torch/Camera Icons (glide DOWN!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (customizing) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.24f, borderAlpha = 0.65f, onClick = {
                        customizing = false; showFontSheet = false; showDepthPopup = false
                    }) {
                        Text("Cancel", color = Color.White, fontSize = 13.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                    }
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.32f, borderAlpha = 0.78f, onClick = {
                        customizing = false; showFontSheet = false; showDepthPopup = false
                    }) {
                        Text("Done", color = Color.White, fontSize = 13.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp))
                    }
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }

            Spacer(Modifier.weight(1f))

            if (customizing && showFontSheet) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp),
                    cornerRadius = 30.dp, glassAlpha = 0.24f, borderAlpha = 0.72f
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Font, Border & Glow", color = Color.White, fontSize = 15.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                            Text("X", color = Color.White.copy(0.85f), fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { showFontSheet = false }.padding(4.dp))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0, 1, 2, 3).forEach { fIdx ->
                                val previewFont = rememberIosClockFontByStyle(fIdx, lockState.clockThickness)
                                val selected = lockState.clockFontIndex == fIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f).height(50.dp).clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) Color.White.copy(0.24f) else Color.White.copy(0.08f))
                                        .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(0.30f), RoundedCornerShape(16.dp))
                                        .clickable { onUpdateLockState(lockState.copy(clockFontIndex = fIdx)) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("12", color = Color.White, fontSize = 24.sp, fontFamily = previewFont, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Text Thickness (Patari - Jadi): ${(lockState.clockThickness * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockThickness, { onUpdateLockState(lockState.copy(clockThickness = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                            Text("Thin Glass Border: ${"%.2f".format(lockState.clockBorderWidth)}", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockBorderWidth, { onUpdateLockState(lockState.copy(clockBorderWidth = it.coerceIn(0f, 4.5f))) }, valueRange = 0f..4.5f)
                            Text("Border Glow: ${(lockState.clockBorderGlow * 100).toInt()}%", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockBorderGlow, { onUpdateLockState(lockState.copy(clockBorderGlow = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                            Text("Glass Opacity: ${(lockState.clockOpacity * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockOpacity, { onUpdateLockState(lockState.copy(clockOpacity = it.coerceIn(0.08f, 1f))) }, valueRange = 0.08f..1f)
                        }

                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            lockClockSwatches.forEach { argb ->
                                val sel = lockState.clockColorArgb == argb
                                Box(
                                    modifier = Modifier
                                        .size(30.dp).clip(CircleShape)
                                        .background(
                                            if (argb == 0x00FFFFFFL) Brush.sweepGradient(listOf(Color(0xFF7CE8FF), Color(0xFFD4C2FF), Color(0xFFFFB5A7), Color(0xFF7CE8FF)))
                                            else Brush.linearGradient(listOf(Color(argb), Color(argb)))
                                        )
                                        .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.White.copy(0.50f), CircleShape)
                                        .clickable { onUpdateLockState(lockState.copy(clockColorArgb = argb)) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Color.White.copy(0.14f)).padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f).clip(CircleShape)
                                    .background(if (lockState.clockGlassMode) Color.White.copy(0.32f) else Color.Transparent)
                                    .border(if (lockState.clockGlassMode) 1.dp else 0.dp, if (lockState.clockGlassMode) Color.White.copy(0.75f) else Color.Transparent, CircleShape)
                                    .clickable { onUpdateLockState(lockState.copy(clockGlassMode = true, clockGlassStyle = "waterdrop_frosted")) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("Glass", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

                            Box(
                                modifier = Modifier.weight(1f).clip(CircleShape)
                                    .background(if (!lockState.clockGlassMode) Color.White.copy(0.32f) else Color.Transparent)
                                    .border(if (!lockState.clockGlassMode) 1.dp else 0.dp, if (!lockState.clockGlassMode) Color.White.copy(0.75f) else Color.Transparent, CircleShape)
                                    .clickable { onUpdateLockState(lockState.copy(clockGlassMode = false, clockGlassStyle = "solid")) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("Solid", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            } else {
                if (customizing && showDepthPopup) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        cornerRadius = 24.dp, glassAlpha = 0.28f, borderAlpha = 0.78f
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(if (lockState.depthEffectEnabled) Color.White.copy(0.24f) else Color.Transparent)
                                    .clickable { onUpdateLockState(lockState.copy(depthEffectEnabled = true)); showDepthPopup = false }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Depth Effect On", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (lockState.depthEffectEnabled) Text("OK", color = Color(0xFF64D2FF), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(if (!lockState.depthEffectEnabled) Color.White.copy(0.24f) else Color.Transparent)
                                    .clickable { onUpdateLockState(lockState.copy(depthEffectEnabled = false)); showDepthPopup = false }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Depth Effect Off", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (!lockState.depthEffectEnabled) Text("OK", color = Color(0xFF64D2FF), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("Depth Sensitivity: ${(lockState.depthSensitivity * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 11.sp)
                            Slider(lockState.depthSensitivity, { onUpdateLockState(lockState.copy(depthSensitivity = it.coerceIn(0.05f, 1f))) }, valueRange = 0.05f..1f)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.weight(1f).clip(CircleShape).background(Color(0xFF0A84FF)).clickable { onRequestPickWallpaper(WallpaperTarget.LOCK) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text("Lock Wallpaper", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(modifier = Modifier.weight(1f).clip(CircleShape).background(Color.White.copy(0.22f)).clickable { cutoutPicker.launch("image/*") }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text("PNG Cutout", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (customizing) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassSurface(Modifier.size(40.dp), 12.dp, 0.24f, borderAlpha = 0.65f, onClick = { onRequestPickWallpaper(WallpaperTarget.LOCK) }) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Image, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                            }
                            LiquidGlassSurface(Modifier.size(40.dp), 20.dp, 0.24f, borderAlpha = 0.65f, onClick = { showDepthPopup = !showDepthPopup }) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Layers, null, tint = if (lockState.depthEffectEnabled) Color(0xFF64D2FF) else Color.White, modifier = Modifier.size(20.dp)) }
                            }
                        }
                        LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.26f, borderAlpha = 0.68f, onClick = { showFontSheet = true; showDepthPopup = false }) {
                            Text("Aa  Font & Border", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = smoothOffsetY * 1.18f
                            alpha = topElementsAlpha
                        },
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (customizing && !lockState.showWidgets) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(22.dp))
                                .border(1.2.dp, Color.White.copy(0.65f), RoundedCornerShape(22.dp))
                                .background(Color.White.copy(0.10f))
                                .clickable { onUpdateLockState(lockState.copy(showWidgets = true)) },
                            contentAlignment = Alignment.Center
                        ) { Text("+  ADD WIDGETS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                    } else if (lockState.showWidgets) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LiquidGlassSurface(
                                Modifier.weight(1f).height(86.dp), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha,
                                onClick = if (customizing) { { onUpdateLockState(lockState.copy(showWidgets = false)) } } else null
                            ) {
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                                    Text("Mehsana 23", color = Color.White, fontSize = 14.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                                    Text("Clear Sky H:31 L:18", color = Color.White.copy(0.84f), fontSize = 11.sp)
                                }
                            }
                            LiquidGlassSurface(
                                Modifier.weight(1f).height(86.dp), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha,
                                onClick = if (customizing) { { onUpdateLockState(lockState.copy(showWidgets = false)) } } else null
                            ) {
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                                    Text(subDate, color = Color.White, fontSize = 14.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                                    Text("Battery $batteryPct%", color = Color.White.copy(0.84f), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Torch & Camera Icons glide smoothly DOWNWARD on swipe-up unlock!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .graphicsLayer {
                            translationY = -smoothOffsetY * 0.96f
                            alpha = bottomIconsAlpha
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        LockActionCircle(iconForAction(lockState.leftAction), lockState.leftAction == "torch" && torchOn, lockState.glassAlpha, lockState.borderAlpha) {
                            if (customizing) onUpdateLockState(lockState.copy(leftAction = if (lockState.leftAction == "torch") "calc" else "torch"))
                            else triggerLockAction(lockState.leftAction, context, onToggleTorch, onOpenCalc, onOpenTimer)
                        }
                        if (customizing) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White.copy(0.85f)), contentAlignment = Alignment.Center) {
                                Text("-", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Box {
                        LockActionCircle(iconForAction(lockState.rightAction), false, lockState.glassAlpha, lockState.borderAlpha) {
                            if (customizing) onUpdateLockState(lockState.copy(rightAction = if (lockState.rightAction == "camera") "timer" else "camera"))
                            else triggerLockAction(lockState.rightAction, context, onToggleTorch, onOpenCalc, onOpenTimer)
                        }
                        if (customizing) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White.copy(0.85f)), contentAlignment = Alignment.Center) {
                                Text("-", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
fun TallClockLockView(
    lockState: LockCustomState,
    depthSubjectBitmap: ImageBitmap?,
    onUpdateLockState: (LockCustomState) -> Unit,
    onRequestPickWallpaper: (WallpaperTarget) -> Unit = {},
    onUnlockProgressChanged: (Float) -> Unit = {},
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCalc: () -> Unit,
    onOpenTimer: () -> Unit,
    onUnlock: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val currentState by rememberUpdatedState(lockState)
    val currentUpdate by rememberUpdatedState(onUpdateLockState)

    var customizing by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showDepthPopup by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val cutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.saveCustomDepthCutout(context, uri)) {
            currentUpdate(
                currentState.copy(
                    depthEffectEnabled = true,
                    lockWallpaperVersion = currentState.lockWallpaperVersion + 1
                )
            )
        }
    }

    val unlockThresholdPx = with(density) { 115.dp.toPx() }
    val smoothOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow * lockState.animationSpeed),
        label = "lockDragY"
    )
    val unlockProgress = (-smoothOffsetY / (unlockThresholdPx * 1.65f)).coerceIn(0f, 1f)
    LaunchedEffect(unlockProgress) { onUnlockProgressChanged(unlockProgress) }
    DisposableEffect(Unit) { onDispose { onUnlockProgressChanged(0f) } }

    val topElementsAlpha = (1f - unlockProgress * 1.15f).coerceIn(0f, 1f)
    val bottomIconsAlpha = (1f - unlockProgress * 1.35f).coerceIn(0f, 1f)

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            batteryPct = readBatteryLevel(context)
            delay(5_000L)
        }
    }

    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val topDate = remember(nowMillis) { SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(dateObj) }
    val subDate = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(dateObj) }
    val hhmm = remember(nowMillis) { SimpleDateFormat("H:mm", Locale.getDefault()).format(dateObj) }
    val iosTextFont = rememberIosTextFont(semiBold = true)

    val clockTopDp = (if (customizing) 50 else 20) + lockState.clockTopOffsetDp.coerceIn(-10, 320)
    val visualClockHeightDp = (lockState.clockSizeSp.coerceIn(64f, 185f) * 0.94f * lockState.clockScaleY.coerceIn(0.50f, 2.50f)).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(customizing) {
                if (customizing) return@pointerInput
                detectTapGestures(
                    onDoubleTap = { customizing = true },
                    onLongPress = { customizing = true }
                )
            }
            .pointerInput(customizing) {
                if (customizing) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = { if (-dragOffsetY > unlockThresholdPx) onUnlock(); dragOffsetY = 0f },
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
        // LAYER 1: Date + Digital Watch (BEHIND stationary subject cutout; glides UP on swipe!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .graphicsLayer {
                    translationY = smoothOffsetY * 1.18f
                    alpha = topElementsAlpha
                }
                .padding(top = clockTopDp.dp, start = 14.dp, end = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = topDate,
                color = Color.White.copy(alpha = 0.96f),
                fontSize = 18.sp,
                fontFamily = iosTextFont,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 2f), 6f))
            )
            Spacer(Modifier.height(4.dp))
            GlassDigitalClockText(timeText = hhmm, lockState = lockState)
        }

        // LAYER 2: 100% STATIONARY HD AI Subject Depth Cutout (NEVER moves away from wallpaper!)
        if (lockState.depthEffectEnabled && depthSubjectBitmap != null) {
            Image(
                bitmap = depthSubjectBitmap,
                contentDescription = "Depth Subject",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (1f - unlockProgress * 1.05f).coerceIn(0f, 1f)
                    }
            )
        }

        // LAYER 3A: Interactive Clock Frame + Curved Bottom-Right Stretch Handle
        if (customizing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = (clockTopDp + 24).dp, start = 20.dp, end = 20.dp)
                    .height(visualClockHeightDp.coerceIn(72.dp, 420.dp))
                    .border(1.4.dp, Color.White.copy(alpha = 0.80f), RoundedCornerShape(24.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val nextTop = (currentState.clockTopOffsetDp + (dragAmount.y / density.density).toInt()).coerceIn(-10, 320)
                            currentUpdate(currentState.copy(clockTopOffsetDp = nextTop))
                        }
                    }
                    .clickable { showFontSheet = !showFontSheet; showDepthPopup = false }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 8.dp, y = 8.dp)
                        .size(46.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nx = (currentState.clockScaleX + dragAmount.x / 230f).coerceIn(0.45f, 1.80f)
                                val ny = (currentState.clockScaleY + dragAmount.y / 170f).coerceIn(0.50f, 2.50f)
                                currentUpdate(currentState.copy(clockScaleX = nx, clockScaleY = ny))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(32.dp)) {
                        drawArc(
                            color = Color.White,
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = false,
                            style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        // LAYER 3B: Top Bar, Customize Controls, Widgets (glide UP) & Torch/Camera Icons (glide DOWN!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (customizing) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.24f, borderAlpha = 0.65f, onClick = {
                        customizing = false; showFontSheet = false; showDepthPopup = false
                    }) {
                        Text("Cancel", color = Color.White, fontSize = 13.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                    }
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.32f, borderAlpha = 0.78f, onClick = {
                        customizing = false; showFontSheet = false; showDepthPopup = false
                    }) {
                        Text("Done", color = Color.White, fontSize = 13.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp))
                    }
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }

            Spacer(Modifier.weight(1f))

            if (customizing && showFontSheet) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp),
                    cornerRadius = 30.dp, glassAlpha = 0.24f, borderAlpha = 0.72f
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Font, Border & Glow", color = Color.White, fontSize = 15.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                            Text("X", color = Color.White.copy(0.85f), fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { showFontSheet = false }.padding(4.dp))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0, 1, 2, 3).forEach { fIdx ->
                                val previewFont = rememberIosClockFontByStyle(fIdx, lockState.clockThickness)
                                val selected = lockState.clockFontIndex == fIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f).height(50.dp).clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) Color.White.copy(0.24f) else Color.White.copy(0.08f))
                                        .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(0.30f), RoundedCornerShape(16.dp))
                                        .clickable { onUpdateLockState(lockState.copy(clockFontIndex = fIdx)) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("12", color = Color.White, fontSize = 24.sp, fontFamily = previewFont, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Text Thickness (Patari - Jadi): ${(lockState.clockThickness * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockThickness, { onUpdateLockState(lockState.copy(clockThickness = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                            Text("Thin Glass Border: ${"%.2f".format(lockState.clockBorderWidth)}", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockBorderWidth, { onUpdateLockState(lockState.copy(clockBorderWidth = it.coerceIn(0f, 4.5f))) }, valueRange = 0f..4.5f)
                            Text("Border Glow: ${(lockState.clockBorderGlow * 100).toInt()}%", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockBorderGlow, { onUpdateLockState(lockState.copy(clockBorderGlow = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                            Text("Glass Opacity: ${(lockState.clockOpacity * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockOpacity, { onUpdateLockState(lockState.copy(clockOpacity = it.coerceIn(0.08f, 1f))) }, valueRange = 0.08f..1f)
                        }

                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            lockClockSwatches.forEach { argb ->
                                val sel = lockState.clockColorArgb == argb
                                Box(
                                    modifier = Modifier
                                        .size(30.dp).clip(CircleShape)
                                        .background(
                                            if (argb == 0x00FFFFFFL) Brush.sweepGradient(listOf(Color(0xFF7CE8FF), Color(0xFFD4C2FF), Color(0xFFFFB5A7), Color(0xFF7CE8FF)))
                                            else Brush.linearGradient(listOf(Color(argb), Color(argb)))
                                        )
                                        .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.White.copy(0.50f), CircleShape)
                                        .clickable { onUpdateLockState(lockState.copy(clockColorArgb = argb)) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Color.White.copy(0.14f)).padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f).clip(CircleShape)
                                    .background(if (lockState.clockGlassMode) Color.White.copy(0.32f) else Color.Transparent)
                                    .border(if (lockState.clockGlassMode) 1.dp else 0.dp, if (lockState.clockGlassMode) Color.White.copy(0.75f) else Color.Transparent, CircleShape)
                                    .clickable { onUpdateLockState(lockState.copy(clockGlassMode = true, clockGlassStyle = "waterdrop_frosted")) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("Glass", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

                            Box(
                                modifier = Modifier.weight(1f).clip(CircleShape)
                                    .background(if (!lockState.clockGlassMode) Color.White.copy(0.32f) else Color.Transparent)
                                    .border(if (!lockState.clockGlassMode) 1.dp else 0.dp, if (!lockState.clockGlassMode) Color.White.copy(0.75f) else Color.Transparent, CircleShape)
                                    .clickable { onUpdateLockState(lockState.copy(clockGlassMode = false, clockGlassStyle = "solid")) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("Solid", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            } else {
                if (customizing && showDepthPopup) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        cornerRadius = 24.dp, glassAlpha = 0.28f, borderAlpha = 0.78f
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(if (lockState.depthEffectEnabled) Color.White.copy(0.24f) else Color.Transparent)
                                    .clickable { onUpdateLockState(lockState.copy(depthEffectEnabled = true)); showDepthPopup = false }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Depth Effect On", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (lockState.depthEffectEnabled) Text("OK", color = Color(0xFF64D2FF), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(if (!lockState.depthEffectEnabled) Color.White.copy(0.24f) else Color.Transparent)
                                    .clickable { onUpdateLockState(lockState.copy(depthEffectEnabled = false)); showDepthPopup = false }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Depth Effect Off", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (!lockState.depthEffectEnabled) Text("OK", color = Color(0xFF64D2FF), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("Depth Sensitivity: ${(lockState.depthSensitivity * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 11.sp)
                            Slider(lockState.depthSensitivity, { onUpdateLockState(lockState.copy(depthSensitivity = it.coerceIn(0.05f, 1f))) }, valueRange = 0.05f..1f)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.weight(1f).clip(CircleShape).background(Color(0xFF0A84FF)).clickable { onRequestPickWallpaper(WallpaperTarget.LOCK) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text("Lock Wallpaper", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(modifier = Modifier.weight(1f).clip(CircleShape).background(Color.White.copy(0.22f)).clickable { cutoutPicker.launch("image/*") }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text("PNG Cutout", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (customizing) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassSurface(Modifier.size(40.dp), 12.dp, 0.24f, borderAlpha = 0.65f, onClick = { onRequestPickWallpaper(WallpaperTarget.LOCK) }) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Image, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                            }
                            LiquidGlassSurface(Modifier.size(40.dp), 20.dp, 0.24f, borderAlpha = 0.65f, onClick = { showDepthPopup = !showDepthPopup }) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Layers, null, tint = if (lockState.depthEffectEnabled) Color(0xFF64D2FF) else Color.White, modifier = Modifier.size(20.dp)) }
                            }
                        }
                        LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.26f, borderAlpha = 0.68f, onClick = { showFontSheet = true; showDepthPopup = false }) {
                            Text("Aa  Font & Border", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = smoothOffsetY * 1.18f
                            alpha = topElementsAlpha
                        },
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (customizing && !lockState.showWidgets) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(22.dp))
                                .border(1.2.dp, Color.White.copy(0.65f), RoundedCornerShape(22.dp))
                                .background(Color.White.copy(0.10f))
                                .clickable { onUpdateLockState(lockState.copy(showWidgets = true)) },
                            contentAlignment = Alignment.Center
                        ) { Text("+  ADD WIDGETS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                    } else if (lockState.showWidgets) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LiquidGlassSurface(
                                Modifier.weight(1f).height(86.dp), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha,
                                onClick = if (customizing) { { onUpdateLockState(lockState.copy(showWidgets = false)) } } else null
                            ) {
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                                    Text("Mehsana 23", color = Color.White, fontSize = 14.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                                    Text("Clear Sky H:31 L:18", color = Color.White.copy(0.84f), fontSize = 11.sp)
                                }
                            }
                            LiquidGlassSurface(
                                Modifier.weight(1f).height(86.dp), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha,
                                onClick = if (customizing) { { onUpdateLockState(lockState.copy(showWidgets = false)) } } else null
                            ) {
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                                    Text(subDate, color = Color.White, fontSize = 14.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                                    Text("Battery $batteryPct%", color = Color.White.copy(0.84f), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Torch & Camera Icons glide smoothly DOWNWARD on swipe-up unlock!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .graphicsLayer {
                            translationY = -smoothOffsetY * 0.96f
                            alpha = bottomIconsAlpha
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        LockActionCircle(iconForAction(lockState.leftAction), lockState.leftAction == "torch" && torchOn, lockState.glassAlpha, lockState.borderAlpha) {
                            if (customizing) onUpdateLockState(lockState.copy(leftAction = if (lockState.leftAction == "torch") "calc" else "torch"))
                            else triggerLockAction(lockState.leftAction, context, onToggleTorch, onOpenCalc, onOpenTimer)
                        }
                        if (customizing) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White.copy(0.85f)), contentAlignment = Alignment.Center) {
                                Text("-", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Box {
                        LockActionCircle(iconForAction(lockState.rightAction), false, lockState.glassAlpha, lockState.borderAlpha) {
                            if (customizing) onUpdateLockState(lockState.copy(rightAction = if (lockState.rightAction == "camera") "timer" else "camera"))
                            else triggerLockAction(lockState.rightAction, context, onToggleTorch, onOpenCalc, onOpenTimer)
                        }
                        if (customizing) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White.copy(0.85f)), contentAlignment = Alignment.Center) {
                                Text("-", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
