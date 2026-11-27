package com.vanraj.ios26

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class AppEntry(val name: String, val pkg: String, val icon: ImageBitmap)
data class ControlPopupInfo(
    val title: String,
    val subtitle: String,
    val settingsIntent: Intent? = null,
    val extraActionLabel: String? = null,
    val onExtraAction: (() -> Unit)? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { IOS26HomeRoot() }
    }
}

@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    blurRadius: Float = 24f,
    tintAlpha: Float = 0.22f,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier.clip(shape)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0f) {
                        renderEffect = RenderEffect.createBlurEffect(
                            blurRadius, blurRadius, Shader.TileMode.CLAMP
                        ).asComposeRenderEffect()
                    }
                }
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = tintAlpha + 0.06f),
                            Color.White.copy(alpha = (tintAlpha * 0.45f).coerceAtLeast(0.05f)),
                            Color.White.copy(alpha = tintAlpha)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.75f),
                            Color.White.copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.58f)
                        )
                    ),
                    shape
                )
        )
        Box(modifier = Modifier.matchParentSize(), content = content)
    }
}

fun toggleSystemFlashlight(context: Context, enable: Boolean): Boolean = runCatching {
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val id = cm.cameraIdList.firstOrNull {
        val c = cm.getCameraCharacteristics(it)
        c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK &&
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    } ?: return false
    cm.setTorchMode(id, enable)
    true
}.getOrDefault(false)

fun isWifiEnabledSafe(context: Context): Boolean = runCatching {
    (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).isWifiEnabled
}.getOrDefault(false)

fun isBluetoothEnabledSafe(context: Context): Boolean = runCatching {
    val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    bm.adapter?.isEnabled == true
}.getOrDefault(false)

@Composable
fun IOS26HomeRoot() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showLockScreen by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) { nowMillis = System.currentTimeMillis(); delay(15_000L) }
    }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            pm.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase() }
                .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm).toImageBitmap(128)) }
        }
    }

    val dockApps = apps.take(4)
    val gridApps = apps.drop(4)
    val pages = remember(gridApps) { if (gridApps.isEmpty()) listOf(emptyList()) else gridApps.chunked(20) }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val timeStr = remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(dateObj) }
    val dateStr = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(dateObj) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LiquidGlassBox(modifier = Modifier.weight(1f).fillMaxHeight().clickable { showLockScreen = true }) {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                        Text("LOCK SCREEN", color = Color.White.copy(0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(timeStr, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                        Text(dateStr, color = Color.White.copy(0.9f), fontSize = 12.sp)
                    }
                }
                LiquidGlassBox(modifier = Modifier.weight(1f).fillMaxHeight().clickable { showControlCenter = true }) {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Control", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Rounded.Tune, "Control Center", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Text("22°", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                        Text("Tap for Glass CC", color = Color.White.copy(0.85f), fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { pageIdx ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(pages[pageIdx], key = { it.pkg }) { app ->
                        AppIconTile(app, true) {
                            context.packageManager.getLaunchIntentForPackage(app.pkg)?.let { context.startActivity(it) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
                repeat(pages.size) { i ->
                    Box(
                        Modifier.padding(horizontal = 3.dp).size(if (pagerState.currentPage == i) 7.dp else 5.dp)
                            .clip(CircleShape).background(if (pagerState.currentPage == i) Color.White else Color.White.copy(0.4f))
                    )
                }
            }
            LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(84.dp), cornerRadius = 30.dp) {
                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    dockApps.forEach { app ->
                        AppIconTile(app, false) {
                            context.packageManager.getLaunchIntentForPackage(app.pkg)?.let { context.startActivity(it) }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showLockScreen, enter = fadeIn() + slideInVertically { it / 4 }, exit = fadeOut() + slideOutVertically { -it / 3 }) {
            TallClockLockScreen(
                nowMillis = nowMillis,
                torchOn = torchOn,
                onToggleTorch = { val n = !torchOn; if (toggleSystemFlashlight(context, n)) torchOn = n },
                onOpenCamera = { runCatching { context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                onUnlock = { showLockScreen = false }
            )
        }
        AnimatedVisibility(visible = showControlCenter, enter = fadeIn() + slideInVertically { -it / 2 }, exit = fadeOut() + slideOutVertically { -it / 2 }) {
            LiquidGlassControlCenter(
                torchOn = torchOn,
                onToggleTorch = { val n = !torchOn; if (toggleSystemFlashlight(context, n)) torchOn = n },
                onDismiss = { showControlCenter = false }
            )
        }
    }
}

@Composable
fun TallClockLockScreen(nowMillis: Long, torchOn: Boolean, onToggleTorch: () -> Unit, onOpenCamera: () -> Unit, onUnlock: () -> Unit) {
    val d = remember(nowMillis) { Date(nowMillis) }
    val dayDateStr = remember(nowMillis) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(d) }
    val hourStr = remember(nowMillis) { SimpleDateFormat("HH", Locale.getDefault()).format(d) }
    val minStr = remember(nowMillis) { SimpleDateFormat("mm", Locale.getDefault()).format(d) }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0A1224).copy(0.88f), Color(0xFF14284B).copy(0.82f), Color(0xFF090D16).copy(0.92f)))
        ).statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 18.dp)) {
                Icon(Icons.Rounded.Lock, "Locked", tint = Color.White.copy(0.9f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(6.dp))
                Text(dayDateStr, color = Color.White.copy(0.92f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(hourStr, color = Color.White, fontSize = 112.sp, lineHeight = 104.sp, fontWeight = FontWeight.Bold)
                    Text(minStr, color = Color.White.copy(0.95f), fontSize = 112.sp, lineHeight = 104.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LiquidGlassBox(Modifier.size(54.dp).clickable(onClick = onToggleTorch), cornerRadius = 27.dp, tintAlpha = if (torchOn) 0.42f else 0.24f) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.FlashlightOn, "Flashlight", tint = if (torchOn) Color(0xFFFFD60A) else Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    LiquidGlassBox(Modifier.height(44.dp).clickable(onClick = onUnlock), cornerRadius = 22.dp, tintAlpha = 0.24f) {
                        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.LockOpen, "Unlock", tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Tap to Unlock", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    LiquidGlassBox(Modifier.size(54.dp).clickable(onClick = onOpenCamera), cornerRadius = 27.dp, tintAlpha = 0.24f) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PhotoCamera, "Camera", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                Box(Modifier.width(136.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(0.85f)).clickable(onClick = onUnlock))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassControlCenter(torchOn: Boolean, onToggleTorch: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var wifiActive by remember { mutableStateOf(isWifiEnabledSafe(context)) }
    var btActive by remember { mutableStateOf(isBluetoothEnabledSafe(context)) }
    var dndOn by remember { mutableStateOf(false) }
    var popupInfo by remember { mutableStateOf<ControlPopupInfo?>(null) }
    var volumeFraction by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()) }
    var brightnessFraction by remember {
        mutableStateOf(runCatching { Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(0.65f).coerceIn(0.05f, 1f))
    }

    LaunchedEffect(Unit) { while (true) { wifiActive = isWifiEnabledSafe(context); btActive = isBluetoothEnabledSafe(context); delay(2_000L) } }

    fun openWirelessPanel(isWifi: Boolean) {
        runCatching {
            val act = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (isWifi) Settings.Panel.ACTION_WIFI else Settings.ACTION_BLUETOOTH_SETTINGS
            } else {
                if (isWifi) Settings.ACTION_WIFI_SETTINGS else Settings.ACTION_BLUETOOTH_SETTINGS
            }
            context.startActivity(Intent(act).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    popupInfo?.let { info ->
        Dialog(onDismissRequest = { popupInfo = null }) {
            LiquidGlassBox(Modifier.fillMaxWidth(), cornerRadius = 26.dp, tintAlpha = 0.34f) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(info.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(info.subtitle, color = Color.White.copy(0.88f), fontSize = 13.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (info.extraActionLabel != null && info.onExtraAction != null) {
                            LiquidGlassBox(Modifier.weight(1f).height(42.dp).clickable { info.onExtraAction.invoke(); popupInfo = null }, cornerRadius = 16.dp, tintAlpha = 0.32f) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(info.extraActionLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                        if (info.settingsIntent != null) {
                            LiquidGlassBox(Modifier.weight(1f).height(42.dp).clickable {
                                runCatching { context.startActivity(info.settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                popupInfo = null
                            }, cornerRadius = 16.dp, tintAlpha = 0.32f) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Open Settings", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                    Text("Close", color = Color.White.copy(0.8f), fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.End).clickable { popupInfo = null })
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.35f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .statusBarsPadding().padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Control Center", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                LiquidGlassBox(Modifier.size(38.dp).clickable { onDismiss() }, cornerRadius = 19.dp, tintAlpha = 0.28f) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ControlActionTile(
                    Modifier.weight(1f).height(126.dp), Icons.Rounded.Wifi, if (wifiActive) Color(0xFF4EA8FF) else Color.White,
                    "Wi-Fi", if (wifiActive) "On • Tap Panel" else "Off • Tap Panel", wifiActive,
                    { openWirelessPanel(true) },
                    { popupInfo = ControlPopupInfo("Wi-Fi Options", "Status: ${if (wifiActive) "Enabled" else "Disabled"}. Open Quick Panel or Wi-Fi Settings.", Intent(Settings.ACTION_WIFI_SETTINGS), "Quick Panel") { openWirelessPanel(true) } }
                )
                ControlActionTile(
                    Modifier.weight(1f).height(126.dp), Icons.Rounded.Bluetooth, if (btActive) Color(0xFF64D2FF) else Color.White,
                    "Bluetooth", if (btActive) "On • Tap Panel" else "Off • Tap Panel", btActive,
                    { openWirelessPanel(false) },
                    { popupInfo = ControlPopupInfo("Bluetooth Options", "Status: ${if (btActive) "Enabled" else "Disabled"}. Open Quick Panel or Bluetooth Settings.", Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Quick Panel") { openWirelessPanel(false) } }
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ControlToggleTile(
                    Modifier.weight(1f).height(92.dp), Icons.Rounded.FlashlightOn, "Flashlight", torchOn, onToggleTorch,
                    { popupInfo = ControlPopupInfo("Flashlight Control", "Torch is ${if (torchOn) "ON" else "OFF"}.", null, if (torchOn) "Turn Off" else "Turn On", onToggleTorch) }
                )
                ControlToggleTile(
                    Modifier.weight(1f).height(92.dp), Icons.Rounded.DoNotDisturbOn, "Focus", dndOn, { dndOn = !dndOn },
                    { popupInfo = ControlPopupInfo("Focus / DND", "Focus is ${if (dndOn) "Active" else "Off"}.", Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), if (dndOn) "Disable" else "Enable") { dndOn = !dndOn } }
                )
            }
            LiquidGlassBox(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).combinedClickable(onClick = {}, onLongClick = {
                    popupInfo = ControlPopupInfo("Display & Sound", "Adjust Brightness and Media Volume sliders directly.", Intent(Settings.ACTION_DISPLAY_SETTINGS))
                }),
                cornerRadius = 24.dp, tintAlpha = 0.24f
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LightMode, "Brightness", tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Brightness", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Slider(
                        value = brightnessFraction,
                        onValueChange = { v ->
                            brightnessFraction = v
                            runCatching { if (Settings.System.canWrite(context)) Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (v * 255).toInt().coerceIn(1, 255)) }
                        },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(0.25f))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, "Volume", tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Media Volume", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Slider(
                        value = volumeFraction,
                        onValueChange = { v ->
                            volumeFraction = v
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVolume).toInt().coerceIn(0, maxVolume), 0)
                        },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(0.25f))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlActionTile(modifier: Modifier, icon: ImageVector, iconTint: Color, title: String, subtitle: String, active: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    LiquidGlassBox(modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick), tintAlpha = if (active) 0.34f else 0.22f) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, title, tint = iconTint, modifier = Modifier.size(28.dp))
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = Color.White.copy(0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlToggleTile(modifier: Modifier, icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    LiquidGlassBox(modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick), cornerRadius = 24.dp, tintAlpha = if (active) 0.38f else 0.20f) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, label, tint = if (active) Color(0xFFFFD60A) else Color.White, modifier = Modifier.size(26.dp))
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun AppIconTile(app: AppEntry, showLabel: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Image(bitmap = app.icon, contentDescription = app.name, modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).border(0.8.dp, Color.White.copy(0.45f), RoundedCornerShape(16.dp)))
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(app.name, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

private fun Drawable.toImageBitmap(size: Int): ImageBitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, size, size)
    draw(canvas)
    return bmp.asImageBitmap()
}
