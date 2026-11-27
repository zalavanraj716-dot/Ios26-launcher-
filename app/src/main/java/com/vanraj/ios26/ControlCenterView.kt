package com.vanraj.ios26

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

private data class CcPopupData(
    val title: String,
    val detail: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val settingsIntent: Intent? = null
)

private fun isWifiOn(context: Context): Boolean = runCatching {
    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    wm?.isWifiEnabled == true
}.getOrDefault(false)

private fun isBtOn(context: Context): Boolean = runCatching {
    val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    bm?.adapter?.isEnabled == true
}.getOrDefault(false)

private fun openWirelessPanel(context: Context, wifi: Boolean) {
    runCatching {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (wifi) Settings.Panel.ACTION_WIFI else Settings.ACTION_BLUETOOTH_SETTINGS
        } else {
            if (wifi) Settings.ACTION_WIFI_SETTINGS else Settings.ACTION_BLUETOOTH_SETTINGS
        }
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlCenterView(
    lockState: LockCustomState,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var wifiOn by remember { mutableStateOf(isWifiOn(context)) }
    var btOn by remember { mutableStateOf(isBtOn(context)) }
    var focusOn by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<CcPopupData?>(null) }

    var volFrac by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol.toFloat())
    }
    var brightFrac by remember {
        mutableFloatStateOf(
            runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
            }.getOrDefault(0.65f).coerceIn(0.05f, 1f)
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            wifiOn = isWifiOn(context)
            btOn = isBtOn(context)
            delay(2_000L)
        }
    }

    popup?.let { item ->
        Dialog(onDismissRequest = { popup = null }) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                glassAlpha = (lockState.glassAlpha + 0.10f).coerceAtMost(0.58f),
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(item.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(item.detail, color = Color.White.copy(0.86f), fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (item.actionLabel != null && item.onAction != null) {
                            CcActionChip(item.actionLabel, Modifier.weight(1f)) {
                                item.onAction.invoke()
                                popup = null
                            }
                        }
                        if (item.settingsIntent != null) {
                            CcActionChip("Settings", Modifier.weight(1f)) {
                                runCatching {
                                    context.startActivity(item.settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                                popup = null
                            }
                        }
                    }
                    Text(
                        "Close",
                        color = Color.White.copy(0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.End).clickable { popup = null }
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.45f))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {}),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Control Center", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                LiquidGlassSurface(
                    modifier = Modifier.size(38.dp),
                    cornerRadius = 19.dp,
                    glassAlpha = lockState.glassAlpha,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha,
                    onClick = onDismiss
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CcTileCard(
                    modifier = Modifier.weight(1f).height(122.dp),
                    icon = Icons.Rounded.Wifi,
                    iconTint = if (wifiOn) Color(0xFF38BDF8) else Color.White,
                    title = "Wi-Fi",
                    subtitle = if (wifiOn) "On • Quick Panel" else "Off • Quick Panel",
                    active = wifiOn,
                    lockState = lockState,
                    onClick = { openWirelessPanel(context, wifi = true) },
                    onLongClick = {
                        popup = CcPopupData(
                            title = "Wi-Fi Options",
                            detail = "State: ${if (wifiOn) "Enabled" else "Disabled"}. Open Quick Panel or full Wi-Fi Settings.",
                            actionLabel = "Quick Panel",
                            onAction = { openWirelessPanel(context, wifi = true) },
                            settingsIntent = Intent(Settings.ACTION_WIFI_SETTINGS)
                        )
                    }
                )
                CcTileCard(
                    modifier = Modifier.weight(1f).height(122.dp),
                    icon = Icons.Rounded.Bluetooth,
                    iconTint = if (btOn) Color(0xFF60A5FA) else Color.White,
                    title = "Bluetooth",
                    subtitle = if (btOn) "On • Devices" else "Off • Devices",
                    active = btOn,
                    lockState = lockState,
                    onClick = { openWirelessPanel(context, wifi = false) },
                    onLongClick = {
                        popup = CcPopupData(
                            title = "Bluetooth Options",
                            detail = "State: ${if (btOn) "Enabled" else "Disabled"}. Open Bluetooth Settings.",
                            actionLabel = "Open Panel",
                            onAction = { openWirelessPanel(context, wifi = false) },
                            settingsIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        )
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CcToggleCard(
                    modifier = Modifier.weight(1f).height(88.dp),
                    icon = Icons.Rounded.FlashlightOn,
                    label = "Flashlight",
                    active = torchOn,
                    lockState = lockState,
                    onClick = onToggleTorch,
                    onLongClick = {
                        popup = CcPopupData(
                            title = "Flashlight",
                            detail = "Torch is ${if (torchOn) "ON" else "OFF"}.",
                            actionLabel = if (torchOn) "Turn Off" else "Turn On",
                            onAction = onToggleTorch
                        )
                    }
                )
                CcToggleCard(
                    modifier = Modifier.weight(1f).height(88.dp),
                    icon = Icons.Rounded.DoNotDisturbOn,
                    label = "Focus",
                    active = focusOn,
                    lockState = lockState,
                    onClick = { focusOn = !focusOn },
                    onLongClick = {
                        popup = CcPopupData(
                            title = "Focus Mode",
                            detail = "Focus is ${if (focusOn) "Active" else "Off"}.",
                            actionLabel = if (focusOn) "Turn Off" else "Turn On",
                            onAction = { focusOn = !focusOn },
                            settingsIntent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        )
                    }
                )
            }

            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            popup = CcPopupData(
                                title = "Brightness & Volume",
                                detail = "Adjust screen brightness and media volume sliders.",
                                settingsIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS)
                            )
                        }
                    ),
                cornerRadius = 26.dp,
                glassAlpha = lockState.glassAlpha,
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LightMode, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Brightness", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Slider(
                        value = brightFrac,
                        onValueChange = { v ->
                            brightFrac = v
                            runCatching {
                                if (Settings.System.canWrite(context)) {
                                    Settings.System.putInt(
                                        context.contentResolver,
                                        Settings.System.SCREEN_BRIGHTNESS,
                                        (v * 255).toInt().coerceIn(1, 255)
                                    )
                                }
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(0.25f)
                        )
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Media Volume", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Slider(
                        value = volFrac,
                        onValueChange = { v ->
                            volFrac = v
                            val target = (v * maxVol).toInt().coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(0.25f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CcTileCard(
    modifier: Modifier,
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    active: Boolean,
    lockState: LockCustomState,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier,
        cornerRadius = 26.dp,
        glassAlpha = if (active) lockState.glassAlpha + 0.10f else lockState.glassAlpha,
        blurRadius = lockState.blurRadius,
        borderAlpha = lockState.borderAlpha,
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(28.dp))
            Column {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color.White.copy(0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CcToggleCard(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean,
    lockState: LockCustomState,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier,
        cornerRadius = 24.dp,
        glassAlpha = lockState.glassAlpha,
        blurRadius = lockState.blurRadius,
        borderAlpha = lockState.borderAlpha,
        activeWhite = active,
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) Color(0xFF0F172A) else Color.White,
                modifier = Modifier.size(25.dp)
            )
            Text(
                label,
                color = if (active) Color(0xFF0F172A) else Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CcActionChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .background(Color.White.copy(0.20f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
