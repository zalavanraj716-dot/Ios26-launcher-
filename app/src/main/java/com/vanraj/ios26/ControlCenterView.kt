package com.vanraj.ios26

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun isWifiOn(context: Context): Boolean = runCatching {
    (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).isWifiEnabled
}.getOrDefault(true)

private fun isBtOn(context: Context): Boolean = runCatching {
    (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter?.isEnabled == true
}.getOrDefault(true)

private fun openWirelessPanel(context: Context, wifi: Boolean) {
    runCatching {
        val action = if (wifi) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS
        } else Settings.ACTION_BLUETOOTH_SETTINGS
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun ControlCenterView(
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit = {},
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    progress: Float = 1f,
    overscrollPx: Float = 0f,
    onSwipeProgressDrag: (Float) -> Unit = {},
    onSwipeProgressEnd: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val iosSemiFont = rememberIosTextFont(semiBold = true)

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
    var isPlaying by remember { mutableStateOf(SystemMediaHelper.isMusicActive(context)) }

    var brightness by remember { mutableFloatStateOf(SystemBrightnessHelper.getCurrentBrightness(context)) }
    var volume by remember { mutableFloatStateOf(SystemVolumeHelper.getCurrentVolume(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            isPlaying = SystemMediaHelper.isMusicActive(context)
            delay(1500L)
        }
    }

    val fillAlpha = lockState.glassAlpha.coerceIn(0.08f, 0.45f)
    val borderAlpha = lockState.borderAlpha.coerceIn(0.15f, 0.90f)
    val waterdrop = lockState.waterdropIntensity.coerceIn(0f, 1f)
    val p = progress.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = ((lockState.wallpaperDimAlpha + 0.12f) * p).coerceIn(0f, 0.56f)))
            .graphicsLayer {
                alpha = p
                translationY = -(1f - p) * 140f + overscrollPx * 0.45f
                val baseScale = 0.91f + 0.09f * p
                val rubberStretch = (overscrollPx / 1500f).coerceIn(-0.04f, 0.07f)
                scaleX = baseScale - rubberStretch * 0.35f
                scaleY = baseScale + rubberStretch
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { onSwipeProgressEnd() },
                        onDragCancel = { onSwipeProgressEnd() },
                        onVerticalDrag = { _, dragAmount ->
                            onSwipeProgressDrag(dragAmount)
                        }
                    )
                }
                .padding(start = 18.dp, end = 26.dp, top = 8.dp, bottom = 58.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                GlassCircleButton(38.dp, fillAlpha, borderAlpha, waterdrop, onClick = { showGlassAdjust = !showGlassAdjust }) {
                    Text("+", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }
                GlassCircleButton(38.dp, fillAlpha, borderAlpha, waterdrop, onClick = onDismiss) {
                    Canvas(modifier = Modifier.size(18.dp)) { drawPowerIcon(Color.White) }
                }
            }

            if (showGlassAdjust) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .waterdropGlass(24.dp, fillAlpha + 0.06f, borderAlpha, waterdrop, Color.Black.copy(alpha = 0.38f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("App Icon Size: ${lockState.iconSizeDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(lockState.iconSizeDp, { onUpdateLockState(lockState.copy(iconSizeDp = it.coerceIn(44f, 72f))) }, valueRange = 44f..72f)
                    Text("Waterdrop Glass Effect: ${(lockState.waterdropIntensity * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(lockState.waterdropIntensity, { onUpdateLockState(lockState.copy(waterdropIntensity = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                    Text("Background Blur: ${lockState.backdropBlurDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(lockState.backdropBlurDp, { onUpdateLockState(lockState.copy(backdropBlurDp = it.coerceIn(0f, 40f))) }, valueRange = 0f..40f)
                    Text("Widget Card Blur: ${lockState.widgetBlurDp.toInt()}dp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(lockState.widgetBlurDp, { onUpdateLockState(lockState.copy(widgetBlurDp = it.coerceIn(0f, 36f))) }, valueRange = 0f..36f)
                    Text("Glass Transparency: ${(lockState.glassAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(lockState.glassAlpha, { onUpdateLockState(lockState.copy(glassAlpha = it.coerceIn(0.06f, 0.45f))) }, valueRange = 0.06f..0.45f)
                    Text("Border Glow: ${(lockState.borderAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(lockState.borderAlpha, { onUpdateLockState(lockState.copy(borderAlpha = it.coerceIn(0.15f, 0.90f))) }, valueRange = 0.15f..0.90f)
                    Text("Wallpaper Darkness: ${(lockState.wallpaperDimAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(lockState.wallpaperDimAlpha, { onUpdateLockState(lockState.copy(wallpaperDimAlpha = it.coerceIn(0f, 0.65f))) }, valueRange = 0f..0.65f)
                }
            }

            // Row 1: Connectivity + Real Music Player Card
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(
                    modifier = Modifier.weight(1f).aspectRatio(1f).waterdropGlass(28.dp, fillAlpha, borderAlpha, waterdrop).padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ToggleCircle(airplaneOn, Color(0xFFFF9500), waterdrop, { airplaneOn = !airplaneOn }) {
                            Canvas(modifier = Modifier.size(22.dp)) { drawAirplaneIcon(Color.White) }
                        }
                        ToggleCircle(airdropOn, Color(0xFF0A84FF), waterdrop, { airdropOn = !airdropOn }) {
                            Canvas(modifier = Modifier.size(22.dp)) { drawAntennaIcon(Color.White) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        ToggleCircle(wifiOn, Color(0xFF0A84FF), waterdrop, { wifiOn = !wifiOn; openWirelessPanel(context, true) }) {
                            Canvas(modifier = Modifier.size(22.dp)) { drawWifiIcon(Color.White) }
                        }
                        Column(modifier = Modifier.size(56.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniToggleDot(cellularOn, Color(0xFF30D158), waterdrop, { cellularOn = !cellularOn }) {
                                    Canvas(modifier = Modifier.size(13.dp)) { drawSignalBars(Color.White) }
                                }
                                MiniToggleDot(bluetoothOn, Color(0xFF0A84FF), waterdrop, { bluetoothOn = !bluetoothOn; openWirelessPanel(context, false) }) {
                                    Text("B", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniToggleDot(false, Color(0xFF30D158), waterdrop, {}) {
                                    Canvas(modifier = Modifier.size(12.dp)) { drawCircle(Color.White.copy(alpha = 0.78f), style = Stroke(1.5.dp.toPx())) }
                                }
                                MiniToggleDot(false, Color(0xFF0A84FF), waterdrop, {}) {
                                    Canvas(modifier = Modifier.size(12.dp)) { drawAntennaIcon(Color.White.copy(alpha = 0.78f)) }
                                }
                            }
                        }
                    }
                }

                // Real Music Player Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .waterdropGlass(28.dp, fillAlpha, borderAlpha, waterdrop)
                        .clickable { SystemMediaHelper.openMusicApp(context) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        if (isPlaying) listOf(Color(0xFFFA2D48), Color(0xFFFF6A88))
                                        else listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.10f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("♫", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier.size(30.dp).waterdropGlass(15.dp, fillAlpha + 0.04f, borderAlpha * 0.7f, waterdrop),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(15.dp)) { drawAntennaIcon(Color.White) }
                        }
                    }
                    Column {
                        Text(
                            text = if (isPlaying) "Now Playing" else "Music",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = iosSemiFont,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isPlaying) "Active Audio" else "Tap to play",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "◀◀",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            modifier = Modifier.clickable {
                                SystemMediaHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                            }.padding(4.dp)
                        )
                        Text(
                            text = if (isPlaying) "❚❚" else "▶",
                            color = Color.White,
                            fontSize = 22.sp,
                            modifier = Modifier.clickable {
                                SystemMediaHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                isPlaying = !isPlaying
                            }.padding(4.dp)
                        )
                        Text(
                            text = "▶▶",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            modifier = Modifier.clickable {
                                SystemMediaHelper.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                            }.padding(4.dp)
                        )
                    }
                }
            }

            // Row 2: Rotation, Silent, Focus + Rubber-Band Brightness & Volume Sliders
            Row(modifier = Modifier.fillMaxWidth().height(152.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        GlassCircleTile(Modifier.weight(1f), rotationLockOn, Color(0xFF30D158).copy(alpha = 0.55f), fillAlpha, borderAlpha, waterdrop, { rotationLockOn = !rotationLockOn }) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                drawArc(Color.White, 30f, 300f, false, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                                drawRoundRect(Color.White, Offset(size.width * 0.34f, size.height * 0.42f), Size(size.width * 0.32f, size.height * 0.26f), CornerRadius(3.dp.toPx()))
                            }
                        }
                        GlassCircleTile(Modifier.weight(1f), silentOn, Color(0xFFFF453A).copy(alpha = 0.55f), fillAlpha, borderAlpha, waterdrop, { silentOn = !silentOn }) {
                            Canvas(modifier = Modifier.size(26.dp)) { drawBellIcon(Color.White) }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth().height(68.dp)
                            .waterdropGlass(34.dp, fillAlpha, borderAlpha, waterdrop, if (focusOn) Color(0xFF5E5CE6).copy(alpha = 0.52f) else Color.Transparent)
                            .clickable { focusOn = !focusOn }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(42.dp).waterdropGlass(21.dp, fillAlpha + 0.08f, borderAlpha * 0.7f, waterdrop), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(20.dp)) { drawMoonIcon(Color.White) }
                        }
                        Text("Focus ⌄", color = Color.White, fontSize = 15.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RubberBandVerticalSlider(
                        value = brightness,
                        onValueChange = { newVal ->
                            brightness = newVal
                            if (!SystemBrightnessHelper.canWriteSettings(context) && !askedWritePerm) {
                                askedWritePerm = true
                                SystemBrightnessHelper.openWriteSettingsPage(context)
                            }
                            SystemBrightnessHelper.setBrightness(context, newVal)
                        },
                        fillAlpha = fillAlpha, borderAlpha = borderAlpha, waterdrop = waterdrop,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { Canvas(modifier = Modifier.size(24.dp)) { drawSunIcon(Color(0xFFFFCC00)) } }

                    RubberBandVerticalSlider(
                        value = volume,
                        onValueChange = { newVal -> volume = newVal; SystemVolumeHelper.setVolume(context, newVal) },
                        fillAlpha = fillAlpha, borderAlpha = borderAlpha, waterdrop = waterdrop,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { Canvas(modifier = Modifier.size(24.dp)) { drawVolumeIcon(Color(0xFF0A84FF)) } }
                }
            }

            // Row 3 & Row 4: Utility Waterdrop Circles
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassCircleTile(Modifier.weight(1f), torchOn, Color(0xFF0A84FF).copy(alpha = 0.55f), fillAlpha, borderAlpha, waterdrop, onToggleTorch) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawFlashlightIcon(Color.White) }
                }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, waterdrop = waterdrop, onClick = {
                    runCatching { context.startActivity(Intent(AlarmClock.ACTION_SET_TIMER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Canvas(modifier = Modifier.size(26.dp)) { drawTimerIcon(Color.White) } }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, waterdrop = waterdrop, onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Canvas(modifier = Modifier.size(26.dp)) { drawCalculatorIcon(Color.White) } }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, waterdrop = waterdrop, onClick = {
                    runCatching { context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Canvas(modifier = Modifier.size(26.dp)) { drawCameraIcon(Color.White) } }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, waterdrop = waterdrop, onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Canvas(modifier = Modifier.size(26.dp)) { drawMirrorIcon(Color.White) } }
                GlassCircleTile(Modifier.weight(1f), false, fillAlpha = fillAlpha, borderAlpha = borderAlpha, waterdrop = waterdrop, onClick = {
                    runCatching { context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Canvas(modifier = Modifier.size(26.dp)) { drawScannerIcon(Color.White) } }
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("♥", color = Color.White, fontSize = 12.sp)
            Text("♫", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
            Canvas(modifier = Modifier.size(12.dp)) { drawAntennaIcon(Color.White.copy(alpha = 0.55f)) }
        }

        // Progressive Swipe-Up Home Handle
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter).fillMaxWidth().height(54.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { onSwipeProgressEnd() },
                        onDragCancel = { onSwipeProgressEnd() },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            onSwipeProgressDrag(dragAmount)
                        }
                    )
                }
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.width(128.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
        }
    }
}

@Composable
private fun RubberBandVerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    fillAlpha: Float,
    borderAlpha: Float,
    waterdrop: Float,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableIntStateOf(1) }
    val stretchAnim = remember { Animatable(0f) }

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = stretchAnim.value
                scaleY = 1f + kotlin.math.abs(s) * 0.08f
                scaleX = 1f - kotlin.math.abs(s) * 0.045f
                translationY = -s * 14f
            }
            .waterdropGlass(28.dp, fillAlpha, borderAlpha, waterdrop)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset -> onValueChange(1f - (offset.y / heightPx.toFloat()).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch { stretchAnim.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) }
                    },
                    onDragCancel = {
                        scope.launch { stretchAnim.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) }
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val raw = 1f - (change.position.y / heightPx.toFloat())
                        onValueChange(raw.coerceIn(0f, 1f))
                        val over = when {
                            raw > 1f -> rubberBandOffset(raw - 1f, 1f)
                            raw < 0f -> rubberBandOffset(raw, 1f)
                            else -> 0f
                        }
                        scope.launch { stretchAnim.snapTo(over) }
                    }
                )
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(value.coerceIn(0.05f, 1f)).background(Color.White.copy(alpha = 0.90f)))
        Box(modifier = Modifier.padding(bottom = 18.dp), contentAlignment = Alignment.Center) { icon() }
    }
}

@Composable
private fun GlassCircleTile(modifier: Modifier = Modifier, active: Boolean = false, activeTint: Color = Color(0xFF0A84FF).copy(alpha = 0.55f), fillAlpha: Float = 0.16f, borderAlpha: Float = 0.35f, waterdrop: Float = 0.78f, onClick: () -> Unit, content: @Composable () -> Unit) {
    val scale by animateFloatAsState(if (active) 1.06f else 1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium), label = "tileBounce")
    Box(
        modifier = modifier.aspectRatio(1f).graphicsLayer { scaleX = scale; scaleY = scale }
            .waterdropGlass(100.dp, fillAlpha, borderAlpha, waterdrop, if (active) activeTint else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun GlassCircleButton(size: Dp, fillAlpha: Float, borderAlpha: Float, waterdrop: Float, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(modifier = Modifier.size(size).waterdropGlass(size / 2f, fillAlpha, borderAlpha, waterdrop).clickable { onClick() }, contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun ToggleCircle(active: Boolean, activeColor: Color, waterdrop: Float, onClick: () -> Unit, content: @Composable () -> Unit) {
    val scale by animateFloatAsState(if (active) 1.07f else 1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium), label = "toggleBounce")
    Box(
        modifier = Modifier.size(56.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .waterdropGlass(28.dp, 0.16f, 0.42f, waterdrop, if (active) activeColor.copy(alpha = 0.82f) else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun MiniToggleDot(active: Boolean, activeColor: Color, waterdrop: Float, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(25.dp)
            .waterdropGlass(13.dp, 0.14f, 0.35f, waterdrop, if (active) activeColor.copy(alpha = 0.85f) else Color.Transparent)
            .clickable { onClick() },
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
        moveTo(size.width * 0.5f, size.height * 0.1f); lineTo(size.width * 0.6f, size.height * 0.42f)
        lineTo(size.width * 0.9f, size.height * 0.55f); lineTo(size.width * 0.9f, size.height * 0.65f)
        lineTo(size.width * 0.58f, size.height * 0.58f); lineTo(size.width * 0.58f, size.height * 0.8f)
        lineTo(size.width * 0.72f, size.height * 0.9f); lineTo(size.width * 0.28f, size.height * 0.9f)
        lineTo(size.width * 0.42f, size.height * 0.8f); lineTo(size.width * 0.42f, size.height * 0.58f)
        lineTo(size.width * 0.1f, size.height * 0.65f); lineTo(size.width * 0.1f, size.height * 0.55f)
        lineTo(size.width * 0.4f, size.height * 0.42f); close()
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
        drawLine(
            color,
            Offset(c.x + (Math.cos(angle) * size.minDimension * 0.34f).toFloat(), c.y + (Math.sin(angle) * size.minDimension * 0.34f).toFloat()),
            Offset(c.x + (Math.cos(angle) * size.minDimension * 0.46f).toFloat(), c.y + (Math.sin(angle) * size.minDimension * 0.46f).toFloat()),
            strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawVolumeIcon(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.18f, size.height * 0.38f); lineTo(size.width * 0.36f, size.height * 0.38f)
        lineTo(size.width * 0.58f, size.height * 0.20f); lineTo(size.width * 0.58f, size.height * 0.80f)
        lineTo(size.width * 0.36f, size.height * 0.62f); lineTo(size.width * 0.18f, size.height * 0.62f); close()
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
    val p = size.width * 0.18f; val l = size.width * 0.22f
    drawLine(color, Offset(p, p), Offset(p + l, p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, p), Offset(p, p + l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, p), Offset(size.width - p - l, p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, p), Offset(size.width - p, p + l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, size.height - p), Offset(p + l, size.height - p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, size.height - p), Offset(p, size.height - p - l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, size.height - p), Offset(size.width - p - l, size.height - p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, size.height - p), Offset(size.width - p, size.height - p - l), strokeWidth = stroke.width, cap = stroke.cap)
}
