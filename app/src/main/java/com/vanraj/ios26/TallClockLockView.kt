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
    "waterdrop_frosted" to "Waterdrop+Frost",
    "waterdrop" to "Waterdrop",
    "frosted" to "Frosted",
    "crystal" to "Crystal",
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
    val dynamicWeight = FontWeight((100 + (thick * 800f).toInt()).coerceIn(100, 900))
    val fontSizeSp = (lockState.clockSizeSp.coerceIn(64f, 185f) * scaleMultiplier).sp
    val lineHeightSp = (lockState.clockSizeSp.coerceIn(64f, 185f) * 0.94f * scaleMultiplier).sp

    // Full continuous thickness stroke for making the entire watch text thin -> ultra bold
    val bodyThickStrokePx = ((thick - 0.15f).coerceAtLeast(0f) * 20f * scaleMultiplier)
    val borderW = lockState.clockBorderWidth.coerceIn(0f, 10f) * scaleMultiplier
    val glow = lockState.clockBorderGlow.coerceIn(0f, 1f)

    val tint = if (lockState.clockColorArgb == 0x00FFFFFFL) Color.White else Color(lockState.clockColorArgb)
    val op = lockState.clockOpacity.coerceIn(0.08f, 1f)
    val isSolid = !lockState.clockGlassMode || lockState.clockGlassStyle == "solid"

    // TransformOrigin(0.5f, 0f) keeps top neatly below Date and stretches DOWNWARD behind the subject!
    val stretchMod = Modifier.graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 0f)
        scaleX = lockState.clockScaleX.coerceIn(0.45f, 1.80f)
        scaleY = lockState.clockScaleY.coerceIn(0.50f, 2.50f)
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = stretchMod) {
        // 1. Adjustable Outer Border Glow Layer (soft luminous halo around edges)
        if (glow > 0.02f && borderW > 0.15f) {
            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    color = tint.copy(alpha = (0.78f * glow).coerceIn(0f, 0.92f)),
                    drawStyle = Stroke(width = (borderW * 2.4f + bodyThickStrokePx * 0.55f + 2f * scaleMultiplier), join = StrokeJoin.Round)
                ),
                modifier = Modifier.blur((6.5f * glow * scaleMultiplier).coerceAtLeast(1f).dp)
            )
        }

        if (isSolid) {
            if (bodyThickStrokePx > 0.5f) {
                Text(
                    text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                    fontSize = fontSizeSp, lineHeight = lineHeightSp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                    style = TextStyle(
                        color = tint.copy(alpha = op),
                        drawStyle = Stroke(width = bodyThickStrokePx, join = StrokeJoin.Round)
                    )
                )
            }
            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    color = tint.copy(alpha = op),
                    shadow = Shadow(Color.Black.copy(alpha = 0.24f), Offset(0f, 4f * scaleMultiplier), 10f * scaleMultiplier)
                )
            )
        } else {
            // Frosted soft interior diffusion
            if (lockState.clockGlassStyle == "waterdrop_frosted" || lockState.clockGlassStyle == "frosted") {
                Text(
                    text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                    fontSize = fontSizeSp, lineHeight = lineHeightSp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                    style = TextStyle(color = tint.copy(alpha = (0.45f * op).coerceIn(0.06f, 0.55f))),
                    modifier = Modifier.blur((5f * scaleMultiplier).dp)
                )
            }

            // Translucent Liquid-Glass body fill (+ thickness boost across entire text!)
            val fillBrush = if (lockState.clockGlassStyle == "prism") {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.78f * op),
                        Color(0xFF9BE7FF).copy(alpha = 0.62f * op),
                        Color(0xFFFFC1E3).copy(alpha = 0.64f * op),
                        Color(0xFFFFF1A8).copy(alpha = 0.72f * op)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        tint.copy(alpha = (0.76f * op).coerceIn(0.04f, 0.88f)),
                        tint.copy(alpha = (0.28f * op).coerceIn(0.02f, 0.45f)),
                        tint.copy(alpha = (0.56f * op).coerceIn(0.04f, 0.72f))
                    )
                )
            }

            if (bodyThickStrokePx > 0.5f) {
                Text(
                    text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                    fontSize = fontSizeSp, lineHeight = lineHeightSp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                    style = TextStyle(
                        brush = fillBrush,
                        drawStyle = Stroke(width = bodyThickStrokePx, join = StrokeJoin.Round)
                    )
                )
            }

            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    brush = fillBrush,
                    shadow = Shadow(Color.Black.copy(alpha = 0.22f), Offset(0f, 5f * scaleMultiplier), 12f * scaleMultiplier)
                )
            )
        }

        // 2. Adjustable Crisp Outer Border Rim (works in both Glass & Solid modes!)
        if (borderW > 0.15f) {
            val rimAlpha = (0.22f + 0.78f * glow).coerceIn(0f, 1f)
            Text(
                text = timeText, fontFamily = clockFont, fontWeight = dynamicWeight,
                fontSize = fontSizeSp, lineHeight = lineHeightSp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                style = TextStyle(
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = rimAlpha),
                            tint.copy(alpha = (rimAlpha * 0.55f).coerceIn(0f, 0.90f)),
                            Color.White.copy(alpha = (rimAlpha * 0.92f).coerceIn(0f, 1f))
                        )
                    ),
                    drawStyle = Stroke(width = (borderW * 1.45f + bodyThickStrokePx * 0.35f), join = StrokeJoin.Round)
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

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.savePickedWallpaper(context, uri)) {
            currentUpdate(currentState.copy(depthEffectEnabled = true, wallpaperVersion = currentState.wallpaperVersion + 1))
        }
    }

    val cutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.saveCustomDepthCutout(context, uri)) {
            currentUpdate(currentState.copy(depthEffectEnabled = true, wallpaperVersion = currentState.wallpaperVersion + 1))
        }
    }

    val unlockThresholdPx = with(density) { 125.dp.toPx() }
    val smoothOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "lockDragY"
    )
    // 0f = locked, 1f = unlocked
    val unlockProgress = (-smoothOffsetY / (unlockThresholdPx * 1.75f)).coerceIn(0f, 1f)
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
    val topDate = remember(nowMillis) { SimpleDateFormat("EEE MMM d", Locale.getDefault()).format(dateObj) }
    val subDate = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(dateObj) }
    val hhmm = remember(nowMillis) { SimpleDateFormat("H:mm", Locale.getDefault()).format(dateObj) }
    val iosTextFont = rememberIosTextFont(semiBold = true)

    val clockTopDp = (if (customizing) 50 else 20) + lockState.clockTopOffsetDp.coerceIn(-10, 320)
    val visualClockHeightDp = (lockState.clockSizeSp.coerceIn(64f, 185f) * 0.94f * lockState.clockScaleY.coerceIn(0.50f, 2.50f)).dp

    // Outer Box stays 100% STATIONARY so the Subject Depth Cutout NEVER shifts away from the Wallpaper!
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
        // LAYER 1: Date + Digital Watch (BEHIND the subject cutout! Moves UP on swipe-up unlock!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .graphicsLayer {
                    translationY = smoothOffsetY * 1.15f
                    alpha = topElementsAlpha
                }
                .padding(top = clockTopDp.dp, start = 14.dp, end = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = topDate,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 18.sp,
                fontFamily = iosTextFont,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.28f), Offset(0f, 2f), 6f))
            )
            Spacer(Modifier.height(4.dp))
            GlassDigitalClockText(timeText = hhmm, lockState = lockState)
        }

        // LAYER 2: 100% STATIONARY Subject Depth Cutout (NEVER moves when watch moves or on swipe!)
        if (lockState.depthEffectEnabled && depthSubjectBitmap != null) {
            Image(
                bitmap = depthSubjectBitmap,
                contentDescription = "Depth Subject",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Stays locked pixel-for-pixel on wallpaper, gently fades on unlock
                        alpha = (1f - unlockProgress * 1.05f).coerceIn(0f, 1f)
                    }
            )
        }

        // LAYER 3A: Interactive Clock Frame + Curved Bottom-Right Handle (ON TOP of subject so always grabbable!)
        if (customizing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = (clockTopDp + 24).dp, start = 20.dp, end = 20.dp)
                    .height(visualClockHeightDp.coerceIn(72.dp, 420.dp))
                    .border(1.4.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(24.dp))
                    // Drag inside box to move ONLY the Watch up/down behind the stationary Subject!
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val nextTop = (currentState.clockTopOffsetDp + (dragAmount.y / density.density).toInt()).coerceIn(-10, 320)
                            currentUpdate(currentState.copy(clockTopOffsetDp = nextTop))
                        }
                    }
                    .clickable { showFontSheet = !showFontSheet; showDepthPopup = false }
            ) {
                // Exact Red-Circled Curved Corner Handle: Drag smoothly for Nani/Moti + Pahori/Slim!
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

        // LAYER 3B: Top Bar, Customize Sheets, Widgets (move UP) & Bottom Light/Camera Icons (move DOWN!)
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
                    cornerRadius = 30.dp,
                    glassAlpha = 0.24f,
                    borderAlpha = 0.72f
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
                            Text("Border Width (Kinari): ${"%.1f".format(lockState.clockBorderWidth)}", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Slider(lockState.clockBorderWidth, { onUpdateLockState(lockState.copy(clockBorderWidth = it.coerceIn(0f, 10f))) }, valueRange = 0f..10f)
                            Text("Border Glow (Kinari Glow): ${(lockState.clockBorderGlow * 100).toInt()}%", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                                Box(modifier = Modifier.weight(1f).clip(CircleShape).background(Color(0xFF0A84FF)).clickable { wallpaperPicker.launch("image/*") }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text("Pick Photo", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                            LiquidGlassSurface(Modifier.size(40.dp), 12.dp, 0.24f, borderAlpha = 0.65f, onClick = { wallpaperPicker.launch("image/*") }) {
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

                // Lock Widgets (slide UP with clock on swipe-up unlock!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = smoothOffsetY * 1.15f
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

                // Torch (Light) & Camera Icons: slide DOWNWARD (-smoothOffsetY > 0) on swipe-up unlock!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .graphicsLayer {
                            translationY = -smoothOffsetY * 0.92f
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
