package com.vanraj.ios26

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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class AppEntry(
    val name: String,
    val pkg: String,
    val icon: ImageBitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IOS26HomeRoot()
        }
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
                            blurRadius,
                            blurRadius,
                            Shader.TileMode.CLAMP
                        ).asComposeRenderEffect()
                    }
                }
                .background(
                    Brush.linearGradient(
                        colors = listOf(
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
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.75f),
                            Color.White.copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.58f)
                        )
                    ),
                    shape = shape
                )
        )
        Box(modifier = Modifier.matchParentSize(), content = content)
    }
}

fun toggleSystemFlashlight(context: Context, enable: Boolean): Boolean {
    return runCatching {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val characteristics = cameraManager.getCameraCharacteristics(id)
            val lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING)
            val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            lensFacing == CameraCharacteristics.LENS_FACING_BACK && hasFlash
        }
        if (cameraId != null) {
            cameraManager.setTorchMode(cameraId, enable)
            true
        } else {
            false
        }
    }.getOrDefault(false)
}

@Composable
fun IOS26HomeRoot() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showLockScreen by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase() }
                .map { ri ->
                    AppEntry(
                        name = ri.loadLabel(pm).toString(),
                        pkg = ri.activityInfo.packageName,
                        icon = ri.loadIcon(pm).toImageBitmap(128)
                    )
                }
        }
    }

    val dockApps = apps.take(4)
    val gridApps = apps.drop(4)
    val pages = remember(gridApps) {
        if (gridApps.isEmpty()) listOf(emptyList()) else gridApps.chunked(20)
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })

    val currentDate = remember(nowMillis) { Date(nowMillis) }
    val timeStr = remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(currentDate) }
    val dateStr = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(currentDate) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassBox(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { showLockScreen = true }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("LOCK SCREEN", color = Color.White.copy(0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(timeStr, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                        Text(dateStr, color = Color.White.copy(0.9f), fontSize = 12.sp)
                    }
                }
                LiquidGlassBox(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { showControlCenter = true }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Control", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Control Center",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text("22°", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                        Text("Tap for Glass CC", color = Color.White.copy(0.85f), fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { pageIdx ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(pages[pageIdx], key = { it.pkg }) { app ->
                        AppIconTile(app = app, showLabel = true) {
                            context.packageManager.getLaunchIntentForPackage(app.pkg)?.let {
                                context.startActivity(it)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (pagerState.currentPage == i) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) Color.White else Color.White.copy(0.4f))
                    )
                }
            }

            LiquidGlassBox(
                modifier = Modifier.fillMaxWidth().height(84.dp),
                cornerRadius = 30.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        AppIconTile(app = app, showLabel = false) {
                            context.packageManager.getLaunchIntentForPackage(app.pkg)?.let {
                                context.startActivity(it)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showLockScreen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 3 })
        ) {
            TallClockLockScreen(
                nowMillis = nowMillis,
                torchOn = torchOn,
                onToggleTorch = {
                    val nextState = !torchOn
                    if (toggleSystemFlashlight(context, nextState)) {
                        torchOn = nextState
                    }
                },
                onOpenCamera = {
                    runCatching {
                        context.startActivity(
                            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                onUnlock = { showLockScreen = false }
            )
        }

        AnimatedVisibility(
            visible = showControlCenter,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 })
        ) {
            LiquidGlassControlCenter(
                torchOn = torchOn,
                onToggleTorch = {
                    val nextState = !torchOn
                    if (toggleSystemFlashlight(context, nextState)) {
                        torchOn = nextState
                    }
                },
                onDismiss = { showControlCenter = false }
            )
        }
    }
}

@Composable
fun TallClockLockScreen(
    nowMillis: Long,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    onUnlock: () -> Unit
) {
    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val dayDateStr = remember(nowMillis) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(dateObj) }
    val hourStr = remember(nowMillis) { SimpleDateFormat("HH", Locale.getDefault()).format(dateObj) }
    val minStr = remember(nowMillis) { SimpleDateFormat("mm", Locale.getDefault()).format(dateObj) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1224).copy(alpha = 0.88f),
                        Color(0xFF14284B).copy(alpha = 0.82f),
                        Color(0xFF090D16).copy(alpha = 0.92f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 18.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dayDateStr,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = hourStr,
                        color = Color.White,
                        fontSize = 112.sp,
                        lineHeight = 104.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = minStr,
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 112.sp,
                        lineHeight = 104.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassBox(
                        modifier = Modifier
                            .size(54.dp)
                            .clickable(onClick = onToggleTorch),
                        cornerRadius = 27.dp,
                        tintAlpha = if (torchOn) 0.42f else 0.24f
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FlashlightOn,
                                contentDescription = "Flashlight",
                                tint = if (torchOn) Color(0xFFFFD60A) else Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    LiquidGlassBox(
                        modifier = Modifier
                            .height(44.dp)
                            .clickable(onClick = onUnlock),
                        cornerRadius = 22.dp,
                        tintAlpha = 0.24f
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = "Unlock",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Tap to Unlock",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    LiquidGlassBox(
                        modifier = Modifier
                            .size(54.dp)
                            .clickable(onClick = onOpenCamera),
                        cornerRadius = 27.dp,
                        tintAlpha = 0.24f
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Camera",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f))
                        .clickable(onClick = onUnlock)
                )
            }
        }
    }
}

@Composable
fun LiquidGlassControlCenter(
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var dndOn by remember { mutableStateOf(false) }
    var volumeFraction by remember {
        mutableStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
        )
    }
    var brightnessFraction by remember {
        mutableStateOf(
            runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
            }.getOrDefault(0.65f).coerceIn(0.05f, 1f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Control Center",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                LiquidGlassBox(
                    modifier = Modifier
                        .size(38.dp)
                        .clickable { onDismiss() },
                    cornerRadius = 19.dp,
                    tintAlpha = 0.28f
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
                LiquidGlassBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clickable {
                            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        },
                    tintAlpha = 0.26f
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi", tint = Color(0xFF4EA8FF), modifier = Modifier.size(28.dp))
                        Column {
                            Text("Wi-Fi", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Settings", color = Color.White.copy(0.75f), fontSize = 11.sp)
                        }
                    }
                }

                LiquidGlassBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clickable {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        },
                    tintAlpha = 0.26f
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = "Bluetooth", tint = Color(0xFF64D2FF), modifier = Modifier.size(28.dp))
                        Column {
                            Text("Bluetooth", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Devices", color = Color.White.copy(0.75f), fontSize = 11.sp)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlToggleTile(
                    modifier = Modifier.weight(1f).height(92.dp),
                    icon = Icons.Rounded.FlashlightOn,
                    label = "Flashlight",
                    active = torchOn,
                    onClick = onToggleTorch
                )
                ControlToggleTile(
                    modifier = Modifier.weight(1f).height(92.dp),
                    icon = Icons.Rounded.DoNotDisturbOn,
                    label = "Focus",
                    active = dndOn,
                    onClick = {
                        dndOn = !dndOn
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                )
            }

            LiquidGlassBox(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                cornerRadius = 24.dp,
                tintAlpha = 0.24f
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LightMode, contentDescription = "Brightness", tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Brightness", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Slider(
                        value = brightnessFraction,
                        onValueChange = { newVal ->
                            brightnessFraction = newVal
                            runCatching {
                                if (Settings.System.canWrite(context)) {
                                    Settings.System.putInt(
                                        context.contentResolver,
                                        Settings.System.SCREEN_BRIGHTNESS,
                                        (newVal * 255).toInt().coerceIn(1, 255)
                                    )
                                }
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume", tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Media Volume", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Slider(
                        value = volumeFraction,
                        onValueChange = { newVal ->
                            volumeFraction = newVal
                            val targetVol = (newVal * maxVolume).toInt().coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ControlToggleTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassBox(
        modifier = modifier.clickable(onClick = onClick),
        cornerRadius = 24.dp,
        tintAlpha = if (active) 0.38f else 0.20f
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFFFFD60A) else Color.White,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppIconTile(app: AppEntry, showLabel: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.name,
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(0.8.dp, Color.White.copy(0.45f), RoundedCornerShape(16.dp))
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.name,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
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
