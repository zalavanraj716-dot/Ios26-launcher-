package com.vanraj.ios26

import android.content.Intent
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
    var customizing by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }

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
    val hhmm = remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(dateObj) }
    val clockFont = rememberIosClockFont()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Row + Customize Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gujarat • IST", color = Color.White.copy(0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                LiquidGlassSurface(
                    cornerRadius = 16.dp,
                    glassAlpha = lockState.glassAlpha,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha,
                    onClick = { customizing = !customizing }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (customizing) Icons.Rounded.Check else Icons.Rounded.Tune,
                            contentDescription = "Customize",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            if (customizing) "Done" else "Customize",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text("$batteryPct%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            // Tall Stretchable Liquid Glass Clock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = lockState.clockTopOffsetDp.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = topDate,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = hhmm,
                    fontFamily = clockFont,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 118.sp,
                    lineHeight = 110.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.graphicsLayer {
                        scaleY = lockState.clockScaleY
                    }
                )
            }

            // Customize Controls Bar (when Customize is active)
            if (customizing) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    glassAlpha = lockState.glassAlpha + 0.06f,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha
                ) {
                    Column(
                        modifier = Modifier.heightIn(max = 270.dp).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Clock Tall Stretch", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.clockScaleY,
                            onValueChange = { onUpdateLockState(lockState.copy(clockScaleY = it.coerceIn(0.9f, 1.55f))) },
                            valueRange = 0.9f..1.55f
                        )
                        Text("Clock Position: ${lockState.clockTopOffsetDp}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.clockTopOffsetDp.toFloat(),
                            onValueChange = { onUpdateLockState(lockState.copy(clockTopOffsetDp = it.toInt().coerceIn(0, 140))) },
                            valueRange = 0f..140f
                        )
                        Text("Glass Transparency: ${(lockState.glassAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.glassAlpha,
                            onValueChange = { onUpdateLockState(lockState.copy(glassAlpha = it.coerceIn(0.06f, 0.45f))) },
                            valueRange = 0.06f..0.45f
                        )
                        Text("Wallpaper Darkness: ${(lockState.wallpaperDimAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.wallpaperDimAlpha,
                            onValueChange = { onUpdateLockState(lockState.copy(wallpaperDimAlpha = it.coerceIn(0f, 0.65f))) },
                            valueRange = 0f..0.65f
                        )
                        Text("Lock Wallpaper Blur: ${lockState.lockBlurDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = lockState.lockBlurDp,
                            onValueChange = { onUpdateLockState(lockState.copy(lockBlurDp = it.coerceIn(0f, 36f))) },
                            valueRange = 0f..36f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
            }

            // Bottom Widgets + Quick Action Buttons + Unlock
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (lockState.showWidgets) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiquidGlassSurface(
                            modifier = Modifier.weight(1f).height(88.dp),
                            cornerRadius = 24.dp,
                            glassAlpha = lockState.glassAlpha,
                            blurRadius = lockState.blurRadius,
                            borderAlpha = lockState.borderAlpha
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("Mehsana • 22°", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Clear Sky • H:30° L:17°", color = Color.White.copy(0.8f), fontSize = 11.sp)
                            }
                        }
                        LiquidGlassSurface(
                            modifier = Modifier.weight(1f).height(88.dp),
                            cornerRadius = 24.dp,
                            glassAlpha = lockState.glassAlpha,
                            blurRadius = lockState.blurRadius,
                            borderAlpha = lockState.borderAlpha
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(subDate, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Battery $batteryPct% • Ready", color = Color.White.copy(0.8f), fontSize = 11.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val leftActive = lockState.leftAction == "torch" && torchOn
                    LockActionCircle(
                        icon = iconForAction(lockState.leftAction),
                        active = leftActive,
                        glassAlpha = lockState.glassAlpha,
                        blurRadius = lockState.blurRadius,
                        borderAlpha = lockState.borderAlpha,
                        onClick = {
                            triggerLockAction(
                                action = lockState.leftAction,
                                context = context,
                                onToggleTorch = onToggleTorch,
                                onOpenCalc = onOpenCalc,
                                onOpenTimer = onOpenTimer
                            )
                        }
                    )

                    LiquidGlassSurface(
                        cornerRadius = 22.dp,
                        glassAlpha = lockState.glassAlpha,
                        blurRadius = lockState.blurRadius,
                        borderAlpha = lockState.borderAlpha,
                        onClick = onUnlock
                    ) {
                        Text(
                            text = "Tap to Unlock",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                        )
                    }

                    LockActionCircle(
                        icon = iconForAction(lockState.rightAction),
                        active = false,
                        glassAlpha = lockState.glassAlpha,
                        blurRadius = lockState.blurRadius,
                        borderAlpha = lockState.borderAlpha,
                        onClick = {
                            triggerLockAction(
                                action = lockState.rightAction,
                                context = context,
                                onToggleTorch = onToggleTorch,
                                onOpenCalc = onOpenCalc,
                                onOpenTimer = onOpenTimer
                            )
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .width(132.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(0.88f))
                        .clickable(onClick = onUnlock)
                )
            }
        }
    }
}

private fun iconForAction(action: String): ImageVector = when (action) {
    "camera" -> Icons.Rounded.PhotoCamera
    "calc" -> Icons.Rounded.Calculate
    "timer" -> Icons.Rounded.Timer
    else -> Icons.Rounded.FlashlightOn
}

private fun triggerLockAction(
    action: String,
    context: android.content.Context,
    onToggleTorch: () -> Unit,
    onOpenCalc: () -> Unit,
    onOpenTimer: () -> Unit
) {
    when (action) {
        "camera" -> runCatching {
            context.startActivity(
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        "calc" -> onOpenCalc()
        "timer" -> onOpenTimer()
        else -> onToggleTorch()
    }
}

@Composable
private fun LockActionCircle(
    icon: ImageVector,
    active: Boolean,
    glassAlpha: Float,
    blurRadius: Float,
    borderAlpha: Float,
    onClick: () -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.size(54.dp),
        cornerRadius = 27.dp,
        glassAlpha = glassAlpha,
        blurRadius = blurRadius,
        borderAlpha = borderAlpha,
        activeWhite = active,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) Color(0xFF0F172A) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun RowScope.LockChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White else Color.White.copy(0.14f))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF0F172A) else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
