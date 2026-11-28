package com.vanraj.ios26

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun isWifiOn(context: Context): Boolean = runCatching {
    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    wm.isWifiEnabled
}.getOrDefault(true)

private fun isBtOn(context: Context): Boolean = runCatching {
    val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    bm.adapter?.isEnabled == true
}.getOrDefault(true)

private fun openWirelessPanel(context: Context, wifi: Boolean) {
    runCatching {
        val action = if (wifi) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS
        } else {
            Settings.ACTION_BLUETOOTH_SETTINGS
        }
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun ControlCenterView(
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit = {},
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val batteryPercent = remember { readBatteryLevel(context) }

    var showGlassAdjust by remember { mutableStateOf(false) }
    var askedWritePerm by remember { mutableStateOf(false) }

    var airplaneOn by remember { mutableStateOf(false) }
    var airdropOn by remember { mutableStateOf(false) }
    var wifiOn by remember { mutableStateOf(isWifiOn(context)) }
    var cellularOn by remember { mutableStateOf(true) }
    var bluetoothOn by remember { mutableStateOf(isBtOn(context)) }
    var rotationLockOn by remember { mutableStateOf(true) }
    var silentOn by remember { mutableStateOf(false) }
    var focusOn by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }

    var brightness by remember { mutableFloatStateOf(SystemBrightnessHelper.getCurrentBrightness(context)) }
    var volume by remember { mutableFloatStateOf(SystemVolumeHelper.getCurrentVolume(context)) }

    val fillAlpha = lockState.glassAlpha.coerceIn(0.10f, 0.45f)
    val borderAlpha = lockState.borderAlpha.coerceIn(0.20f, 0.85f)

    val glassBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = fillAlpha + 0.08f), Color.White.copy(alpha = fillAlpha))
    )
    val borderBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = borderAlpha + 0.12f), Color.White.copy(alpha = borderAlpha * 0.45f))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (lockState.wallpaperDimAlpha + 0.12f).coerceIn(0.08f, 0.58f)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 26.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(38.dp, fillAlpha, borderAlpha, onClick = { showGlassAdjust = !showGlassAdjust }) {
                    Text("+", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }
                GlassCircleButton(38.dp, fillAlpha, borderAlpha, onClick = onDismiss) {
                    Canvas(modifier = Modifier.size(18.dp)) { drawPowerIcon(Color.White) }
                }
            }

            if (showGlassAdjust) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, borderBrush, RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Background Blur (Quick Center & Widgets): ${lockState.backdropBlurDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = lockState.backdropBlurDp,
                        onValueChange = { onUpdateLockState(lockState.copy(backdropBlurDp = it.coerceIn(0f, 40f))) },
                        valueRange = 0f..40f
                    )
                    Text("Glass Transparency: ${(lockState.glassAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = lockState.glassAlpha,
                        onValueChange = { onUpdateLockState(lockState.copy(glassAlpha = it.coerceIn(0.08f, 0.45f))) },
                        valueRange = 0.08f..0.45f
                    )
                    Text("Border Glow: ${(lockState.borderAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = lockState.borderAlpha,
                        onValueChange = { onUpdateLockState(lockState.copy(borderAlpha = it.coerceIn(0.15f, 0.90f))) },
                        valueRange = 0.15f..0.90f
                    )
                    Text("Wallpaper Darkness: ${(lockState.wallpaperDimAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = lockState.wallpaperDimAlpha,
                        onValueChange = { onUpdateLockState(lockState.copy(wallpaperDimAlpha = it.coerceIn(0f, 0.65f))) },
                        valueRange = 0f..0.65f
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(modifier = Modifier.size(18.dp)) { drawWifiIcon(Color.White) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$batteryPercent%", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Canvas(modifier = Modifier.size(width = 24.dp, height = 12.dp)) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.5f),
                            size = Size(size.width - 3.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        val fillW = ((size.width - 7.dp.toPx()) * (batteryPercent.coerceIn(0, 100) / 100f))
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                            size = Size(fillW, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassBrush)
                        .border(1.dp, borderBrush, RoundedCornerShape(26.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ToggleCircle(airplaneOn, Color(0xFFFF9500), { airplaneOn = !airplaneOn }) {
                            Canvas(modifier = Modifier.size(22.dp)) { drawAirplaneIcon(Color.White) }
                        }
                        ToggleCircle(airdropOn, Color(0xFF0A84FF), { airdropOn = !airdropOn }) {
                            Canvas(modifier = Modifier.size(22.dp)) { drawAntennaIcon(Color.White) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToggleCircle(wifiOn, Color(0xFF0A84FF), {
                            wifiOn = !wifiOn
                            openWirelessPanel(context, wifi = true)
                        }) {
                            Canvas(modifier = Modifier.size(22.dp)) { drawWifiIcon(Color.White) }
                        }
                        Column(modifier = Modifier.size(56.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniToggleDot(cellularOn, Color(0xFF30D158), { cellularOn = !cellularOn }) {
                                    Canvas(modifier = Modifier.size(13.dp)) { drawSignalBars(Color.White) }
                                }
                                MiniToggleDot(bluetoothOn, Color(0xFF0A84FF), {
                                    bluetoothOn = !bluetoothOn
                                    openWirelessPanel(context, wifi = false)
                                }) {
                                    Text("B", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniToggleDot(false, Color(0xFF30D158), {}) {
                                    Canvas(modifier = Modifier.size(12.dp)) {
                                        drawCircle(Color.White.copy(alpha = 0.7f), style = Stroke(1.5.dp.toPx()))
                                    }
                                }
                                MiniToggleDot(false, Color(0xFF0A84FF), {}) {
                                    Canvas(modifier = Modifier.size(12.dp)) { drawAntennaIcon(Color.White.copy(alpha = 0.7f)) }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassBrush)
                        .border(1.dp, borderBrush, RoundedCornerShape(26.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(15.dp)) { drawAntennaIcon(Color.White) }
                        }
                    }
                    Text(
                        text = if (isPlaying) "Playing Music" else "Not Playing",
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◀◀", color = Color.White.copy(alpha = 0.80f), fontSize = 14.sp, modifier = Modifier.clickable { })
                        Text(if (isPlaying) "❚❚" else "▶", color = Color.White, fontSize = 20.sp, modifier = Modifier.clickable { isPlaying = !isPlaying })
                        Text("▶▶", color = Color.White.copy(alpha = 0.80f), fontSize = 14.sp, modifier = Modifier.clickable { })
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().height(152.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        GlassCircleTile(Modifier.weight(1f), rotationLockOn, Color(0xFF30D158).copy(alpha = 0.50f), fillAlpha, borderAlpha, { rotationLockOn = !rotationLockOn }) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                drawArc(Color.White, 30f, 300f, false, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                                drawRoundRect(Color.White, Offset(size.width * 0.34f, size.height * 0.42f), Size(size.width * 0.32f, size.height * 0.26f), CornerRadius(3.dp.toPx()))
                            }
                        }
                        GlassCircleTile(Modifier.weight(1f), silentOn, Color(0xFFFF453A).copy(alpha = 0.50f), fillAlpha, borderAlpha, { silentOn = !silentOn }) {
                            Canvas(modifier = Modifier.size(26.dp)) { drawBellIcon(Color.White) }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(CircleShape)
                            .background(if (focusOn) Color(0xFF5E5CE6).copy(alpha = 0.50f) else Color.White.copy(alpha = fillAlpha))
                            .border(1.dp, borderBrush, CircleShape)
                            .clickable { focusOn = !focusOn }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(20.dp)) { drawMoonIcon(Color.White) }
                        }
                        Text("Focus ⌄", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    VerticalGlassSlider(
                        value = brightness,
                        onValueChange = { newVal ->
                            brightness = newVal
                            if (!SystemBrightnessHelper.canWriteSettings(context) && !askedWritePerm) {
                                askedWritePerm = true
                                SystemBrightnessHelper.openWriteSettingsPage(context)
                            }
                            SystemBrightnessHelper.setBrightness(context, newVal)
                        },
                        fillAlpha = fillAlpha,
                        borderAlpha = borderAlpha,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        Canvas(modifier = Modifier.size(24.dp)) { drawSunIcon(Color(0xFFFFCC00)) }
                    }
                    VerticalGlassSlider(
                        value = volume,
                        onValueChange = { newVal ->
                            volume = newVal
                            SystemVolumeHelper.setVolume(context, newVal)
                        },
                        fillAlpha = fillAlpha,
                        borderAlpha = borderAlpha,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        Canvas(modifier = Modifier.size(24.dp)) { drawVolumeIcon(Color(0xFF0A84FF)) }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassCircleTile(Modifier.weight(1f), torchOn, Color(0xFF0A84FF).copy(alpha = 0.50f), fillAlpha, borderAlpha, onToggleTorch) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawFlashlightIcon(Color.White) }
                }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, onClick = {
                    runCatching { context.startActivity(Intent(AlarmClock.ACTION_SET_TIMER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawTimerIcon(Color.White) }
                }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawCalculatorIcon(Color.White) }
                }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, onClick = {
                    runCatching { context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawCameraIcon(Color.White) }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawMirrorIcon(Color.White) }
                }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, onClick = {
                    runCatching { context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawScannerIcon(Color.White) }
                }
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("♥", color = Color.White, fontSize = 12.sp)
            Text("♫", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
            Canvas(modifier = Modifier.size(12.dp)) { drawAntennaIcon(Color.White.copy(alpha = 0.5f)) }
        }
    }
}

@Composable
private fun VerticalGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    fillAlpha: Float,
    borderAlpha: Float,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    var heightPx by remember { mutableIntStateOf(1) }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = fillAlpha))
            .border(1.dp, Color.White.copy(alpha = borderAlpha), shape)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset -> onValueChange(1f - (offset.y / heightPx.toFloat()).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    onValueChange(1f - (change.position.y / heightPx.toFloat()).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(value.coerceIn(0.05f, 1f)).background(Color.White.copy(alpha = 0.92f)))
        Box(modifier = Modifier.padding(bottom = 18.dp), contentAlignment = Alignment.Center) { icon() }
    }
}

@Composable
private fun GlassCircleTile(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    activeTint: Color = Color(0xFF0A84FF).copy(alpha = 0.45f),
    fillAlpha: Float = 0.16f,
    borderAlpha: Float = 0.30f,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(if (active) activeTint else Color.White.copy(alpha = fillAlpha))
            .border(1.dp, Color.White.copy(alpha = borderAlpha), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun GlassCircleButton(size: Dp, fillAlpha: Float, borderAlpha: Float, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = fillAlpha))
            .border(1.dp, Color.White.copy(alpha = borderAlpha), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun ToggleCircle(active: Boolean, activeColor: Color, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(56.dp).clip(CircleShape).background(if (active) activeColor else Color.White.copy(alpha = 0.16f)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun MiniToggleDot(active: Boolean, activeColor: Color, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(25.dp).clip(CircleShape).background(if (active) activeColor else Color.White.copy(alpha = 0.14f)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

private fun DrawScope.drawPowerIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawArc(color, -60f, 300f, false, style = stroke)
    drawLine(color, Offset(size.width / 2f, 1.dp.toPx()), Offset(size.width / 2f, size.height * 0.48f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawWifiIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawArc(color, -135f, 90f, false, Offset(0f, size.height * 0.15f), Size(size.width, size.height), style = stroke)
    drawArc(color, -135f, 90f, false, Offset(size.width * 0.22f, size.height * 0.38f), Size(size.width * 0.56f, size.height * 0.56f), style = stroke)
    drawCircle(color, 2.dp.toPx(), Offset(size.width / 2f, size.height * 0.82f))
}

private fun DrawScope.drawAirplaneIcon(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.5f, size.height * 0.1f)
        lineTo(size.width * 0.6f, size.height * 0.42f)
        lineTo(size.width * 0.9f, size.height * 0.55f)
        lineTo(size.width * 0.9f, size.height * 0.65f)
        lineTo(size.width * 0.58f, size.height * 0.58f)
        lineTo(size.width * 0.58f, size.height * 0.8f)
        lineTo(size.width * 0.72f, size.height * 0.9f)
        lineTo(size.width * 0.28f, size.height * 0.9f)
        lineTo(size.width * 0.42f, size.height * 0.8f)
        lineTo(size.width * 0.42f, size.height * 0.58f)
        lineTo(size.width * 0.1f, size.height * 0.65f)
        lineTo(size.width * 0.1f, size.height * 0.55f)
        lineTo(size.width * 0.4f, size.height * 0.42f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawAntennaIcon(color: Color) {
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(color, 2.dp.toPx(), Offset(size.width / 2f, size.height * 0.55f))
    drawArc(color, -150f, 120f, false, Offset(size.width * 0.2f, size.height * 0.25f), Size(size.width * 0.6f, size.height * 0.6f), style = stroke)
    drawArc(color, -150f, 120f, false, Offset(size.width * 0.05f, size.height * 0.1f), Size(size.width * 0.9f, size.height * 0.9f), style = stroke)
}

private fun DrawScope.drawSignalBars(color: Color) {
    val barW = size.width / 6f
    for (i in 0..3) {
        val h = size.height * (0.35f + i * 0.2f)
        drawRoundRect(color, Offset(i * (barW * 1.4f), size.height - h), Size(barW, h), CornerRadius(1.dp.toPx()))
    }
}

private fun DrawScope.drawBellIcon(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.5f, size.height * 0.15f)
        cubicTo(size.width * 0.25f, size.height * 0.15f, size.width * 0.25f, size.height * 0.65f, size.width * 0.15f, size.height * 0.72f)
        lineTo(size.width * 0.85f, size.height * 0.72f)
        cubicTo(size.width * 0.75f, size.height * 0.65f, size.width * 0.75f, size.height * 0.15f, size.width * 0.5f, size.height * 0.15f)
        close()
    }
    drawPath(path, color)
    drawCircle(color, 2.5.dp.toPx(), Offset(size.width * 0.5f, size.height * 0.84f))
}

private fun DrawScope.drawMoonIcon(color: Color) {
    drawCircle(color, size.minDimension * 0.38f, Offset(size.width * 0.46f, size.height * 0.5f))
    drawCircle(Color(0xFF3A3A5A), size.minDimension * 0.30f, Offset(size.width * 0.62f, size.height * 0.40f))
}

private fun DrawScope.drawSunIcon(color: Color) {
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(color, size.minDimension * 0.24f, c)
    for (i in 0 until 8) {
        val angle = Math.toRadians((i * 45).toDouble())
        val start = Offset(c.x + (Math.cos(angle) * size.minDimension * 0.34f).toFloat(), c.y + (Math.sin(angle) * size.minDimension * 0.34f).toFloat())
        val end = Offset(c.x + (Math.cos(angle) * size.minDimension * 0.46f).toFloat(), c.y + (Math.sin(angle) * size.minDimension * 0.46f).toFloat())
        drawLine(color, start, end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawVolumeIcon(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.18f, size.height * 0.38f)
        lineTo(size.width * 0.36f, size.height * 0.38f)
        lineTo(size.width * 0.58f, size.height * 0.20f)
        lineTo(size.width * 0.58f, size.height * 0.80f)
        lineTo(size.width * 0.36f, size.height * 0.62f)
        lineTo(size.width * 0.18f, size.height * 0.62f)
        close()
    }
    drawPath(path, color)
    drawArc(color, -45f, 90f, false, Offset(size.width * 0.52f, size.height * 0.32f), Size(size.width * 0.28f, size.height * 0.36f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawFlashlightIcon(color: Color) {
    drawRoundRect(color, Offset(size.width * 0.32f, size.height * 0.14f), Size(size.width * 0.36f, size.height * 0.18f), CornerRadius(2.dp.toPx()))
    drawRoundRect(color, Offset(size.width * 0.38f, size.height * 0.35f), Size(size.width * 0.24f, size.height * 0.52f), CornerRadius(3.dp.toPx()))
}

private fun DrawScope.drawTimerIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(color, size.minDimension * 0.38f, Offset(size.width / 2f, size.height * 0.54f), style = stroke)
    drawLine(color, Offset(size.width / 2f, size.height * 0.54f), Offset(size.width * 0.68f, size.height * 0.38f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawCalculatorIcon(color: Color) {
    drawRoundRect(color, Offset(size.width * 0.22f, size.height * 0.14f), Size(size.width * 0.56f, size.height * 0.72f), CornerRadius(4.dp.toPx()), style = Stroke(width = 1.8.dp.toPx()))
    drawRect(color, Offset(size.width * 0.30f, size.height * 0.22f), Size(size.width * 0.40f, size.height * 0.14f))
}

private fun DrawScope.drawCameraIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx())
    drawRoundRect(color, Offset(size.width * 0.14f, size.height * 0.28f), Size(size.width * 0.72f, size.height * 0.48f), CornerRadius(5.dp.toPx()), style = stroke)
    drawCircle(color, size.minDimension * 0.14f, Offset(size.width / 2f, size.height * 0.52f), style = stroke)
}

private fun DrawScope.drawMirrorIcon(color: Color) {
    val stroke = Stroke(width = 1.8.dp.toPx())
    drawRoundRect(color, Offset(size.width * 0.16f, size.height * 0.22f), Size(size.width * 0.48f, size.height * 0.40f), CornerRadius(3.dp.toPx()), style = stroke)
    drawRoundRect(color, Offset(size.width * 0.36f, size.height * 0.38f), Size(size.width * 0.48f, size.height * 0.40f), CornerRadius(3.dp.toPx()), style = stroke)
}

private fun DrawScope.drawScannerIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    val p = size.width * 0.18f
    val l = size.width * 0.22f
    drawLine(color, Offset(p, p), Offset(p + l, p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, p), Offset(p, p + l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, p), Offset(size.width - p - l, p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, p), Offset(size.width - p, p + l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, size.height - p), Offset(p + l, size.height - p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, size.height - p), Offset(p, size.height - p - l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, size.height - p), Offset(size.width - p - l, size.height - p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, size.height - p), Offset(size.width - p, size.height - p - l), strokeWidth = stroke.width, cap = stroke.cap)
}
