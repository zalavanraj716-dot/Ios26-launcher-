package com.vanraj.ios26

import android.content.Intent
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TallClockLockView(
    lockState: LockCustomState,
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

    val depthPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onUpdateLockState(lockState.copy(depthForegroundUri = uri.toString(), depthEffectEnabled = true))
        }
    }

    val depthBitmap: ImageBitmap? = remember(lockState.depthForegroundUri) {
        if (lockState.depthForegroundUri.isBlank()) null
        else runCatching {
            context.contentResolver.openInputStream(Uri.parse(lockState.depthForegroundUri))?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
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
    val topDate = remember(nowMillis) { SimpleDateFormat("EEE d  •  HH:mm", Locale.getDefault()).format(dateObj) }
    val subDate = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(dateObj) }
    val hhmm = remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(dateObj) }
    val clockFont = rememberIosClockFont()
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
        // Layer 1: Digital Clock (with 4-way size/width/height stretch + interactive corner drag handle)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = (44 + lockState.clockTopOffsetDp).dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(topDate, color = Color.White.copy(alpha = 0.94f), fontSize = 17.sp, fontFamily = iosTextFont, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (customizing) {
                            Modifier
                                .border(1.4.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 8.dp, vertical = 14.dp)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = hhmm,
                    fontFamily = clockFont,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = lockState.clockSizeSp.coerceIn(64f, 185f).sp,
                    lineHeight = (lockState.clockSizeSp * 0.92f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier.graphicsLayer {
                        scaleX = lockState.clockScaleX.coerceIn(0.55f, 1.65f)
                        scaleY = lockState.clockScaleY.coerceIn(0.60f, 2.20f)
                    }
                )

                // iOS 26 Corner Drag Handle to stretch clock Patari/Pahori & Chapati/Lambi live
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

        // Layer 2: Depth Effect Foreground Overlap (overlaps bottom of clock digits just like iOS 26!)
        if (lockState.depthEffectEnabled) {
            if (depthBitmap != null) {
                Image(
                    bitmap = depthBitmap,
                    contentDescription = "Depth Foreground",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(lockState.depthHeightFraction.coerceIn(0.15f, 0.72f))
                )
            } else {
                // Soft atmospheric foreground depth mist mask over bottom of clock
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(lockState.depthHeightFraction.coerceIn(0.15f, 0.72f))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xFF142126).copy(alpha = 0.28f * lockState.depthEdgeSoftness),
                                    Color(0xFF0E181C).copy(alpha = 0.56f * lockState.depthEdgeSoftness),
                                    Color(0xFF080E12).copy(alpha = 0.72f * lockState.depthEdgeSoftness)
                                )
                            )
                        )
                )
            }
        }

        // Layer 3: Top Bar, Customize Controls, Bottom Widgets & Actions
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (customizing) Arrangement.SpaceBetween else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (customizing) {
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha, onClick = { customizing = false }) {
                        Text("Cancel", color = Color.White, fontSize = 12.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                    }
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = lockState.glassAlpha + 0.10f, borderAlpha = lockState.borderAlpha, onClick = { customizing = false }) {
                        Text("Done", color = Color.White, fontSize = 12.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp))
                    }
                } else {
                    LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha, onClick = { customizing = true }) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, "Customize", tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Customize", color = Color.White, fontSize = 11.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (customizing) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    glassAlpha = (lockState.glassAlpha + 0.10f).coerceAtMost(0.48f),
                    borderAlpha = lockState.borderAlpha
                ) {
                    Column(
                        modifier = Modifier.heightIn(max = 310.dp).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Depth Effect", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.clip(CircleShape).background(Color(0xFF0A84FF)).clickable { depthPhotoPicker.launch("image/*") }.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(if (depthBitmap != null) "Change Photo" else "Pick Depth PNG", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Switch(lockState.depthEffectEnabled, { onUpdateLockState(lockState.copy(depthEffectEnabled = it)) })
                            }
                        }
                        if (lockState.depthEffectEnabled) {
                            Text("Depth Height: ${(lockState.depthHeightFraction * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                            Slider(lockState.depthHeightFraction, { onUpdateLockState(lockState.copy(depthHeightFraction = it.coerceIn(0.15f, 0.72f))) }, valueRange = 0.15f..0.72f)
                            if (depthBitmap == null) {
                                Text("Depth Veil Strength: ${(lockState.depthEdgeSoftness * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                                Slider(lockState.depthEdgeSoftness, { onUpdateLockState(lockState.copy(depthEdgeSoftness = it.coerceIn(0.1f, 1f))) }, valueRange = 0.1f..1f)
                            }
                        }
                        Text("Clock Size (Nani - Moti): ${lockState.clockSizeSp.toInt()}sp", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockSizeSp, { onUpdateLockState(lockState.copy(clockSizeSp = it.coerceIn(64f, 185f))) }, valueRange = 64f..185f)
                        Text("Clock Height (Chapati - Lambi): ${"%.2f".format(lockState.clockScaleY)}x", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockScaleY, { onUpdateLockState(lockState.copy(clockScaleY = it.coerceIn(0.60f, 2.20f))) }, valueRange = 0.60f..2.20f)
                        Text("Clock Width (Patari - Pahori): ${"%.2f".format(lockState.clockScaleX)}x", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockScaleX, { onUpdateLockState(lockState.copy(clockScaleX = it.coerceIn(0.55f, 1.65f))) }, valueRange = 0.55f..1.65f)
                        Text("Clock Position (Up - Down): ${lockState.clockTopOffsetDp}dp", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.clockTopOffsetDp.toFloat(), { onUpdateLockState(lockState.copy(clockTopOffsetDp = it.toInt().coerceIn(0, 150))) }, valueRange = 0f..150f)
                        Text("Lock Wallpaper Blur: ${lockState.lockBlurDp.toInt()}dp", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.lockBlurDp, { onUpdateLockState(lockState.copy(lockBlurDp = it.coerceIn(0f, 50f))) }, valueRange = 0f..50f)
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

                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LockActionCircle(iconForAction(lockState.leftAction), lockState.leftAction == "torch" && torchOn, lockState.glassAlpha, lockState.borderAlpha) {
                        triggerLockAction(lockState.leftAction, context, onToggleTorch, onOpenCalc, onOpenTimer)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable { onUnlock() }.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Swipe up to unlock", color = Color.White.copy(alpha = 0.86f), fontSize = 12.sp, fontFamily = iosTextFont, fontWeight = FontWeight.Medium)
                        Box(modifier = Modifier.width(128.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.90f)))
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
