package com.vanraj.ios26

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class HomeAppItem(
    val name: String,
    val pkg: String,
    val icon: ImageBitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        enableEdgeToEdge()
        setContent {
            Ios26LauncherRoot()
        }
    }
}

@Composable
fun Ios26LauncherRoot() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<HomeAppItem>>(emptyList()) }
    var showLock by remember { mutableStateOf(true) }
    var showCc by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var homeOverlayOrWidgetOpen by remember { mutableStateOf(false) }
    var lockState by remember { mutableStateOf(LockCustomState(clockScaleY = 1.42f)) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(mainIntent, 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase() }
                .map { ri ->
                    HomeAppItem(
                        name = ri.loadLabel(pm).toString(),
                        pkg = ri.activityInfo.packageName,
                        icon = ri.loadIcon(pm).toBitmap128()
                    )
                }
        }
    }

    // System live wallpaper blur (Android 12+) when Quick Center, Widgets/Folders, or Lock blur is active
    val targetWallpaperBlurDp = when {
        showCc -> lockState.backdropBlurDp
        showLock -> lockState.lockBlurDp
        homeOverlayOrWidgetOpen -> lockState.backdropBlurDp
        else -> 0f
    }.coerceIn(0f, 40f)

    LaunchedEffect(targetWallpaperBlurDp) {
        val activity = context as? Activity ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val px = (targetWallpaperBlurDp * context.resources.displayMetrics.density)
                    .toInt()
                    .coerceIn(0, 120)
                if (px > 0) {
                    activity.window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    activity.window.setBackgroundBlurRadius(px)
                    activity.window.attributes = activity.window.attributes.apply {
                        blurBehindRadius = px
                    }
                } else {
                    activity.window.setBackgroundBlurRadius(0)
                    activity.window.attributes = activity.window.attributes.apply {
                        blurBehindRadius = 0
                    }
                    activity.window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }
    }

    val homeBlurDp = if (showCc) lockState.backdropBlurDp.coerceIn(0f, 40f) else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = lockState.wallpaperDimAlpha.coerceIn(0f, 0.70f)))
    ) {
        // Home Screen renders ONLY when unlocked, so NO icons show behind Lock Screen
        AnimatedVisibility(visible = !showLock, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(homeBlurDp.dp)
            ) {
                HomeScreenView(
                    apps = apps,
                    lockState = lockState,
                    onUpdateLockState = { lockState = it },
                    onOpenLockScreen = { showLock = true },
                    onOpenControlCenter = { showCc = true },
                    onBackdropBlurRequested = { homeOverlayOrWidgetOpen = it }
                )

                if (showCc) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                    )
                }
            }
        }

        // Lock Screen shows directly over the live wallpaper
        AnimatedVisibility(visible = showLock, enter = fadeIn(), exit = fadeOut()) {
            TallClockLockView(
                lockState = lockState,
                onUpdateLockState = { lockState = it },
                torchOn = torchOn,
                onToggleTorch = {
                    val next = !torchOn
                    if (toggleTorchSafe(context, next)) torchOn = next
                },
                onOpenCalc = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_MAIN)
                                .addCategory(Intent.CATEGORY_APP_CALCULATOR)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                onOpenTimer = {
                    runCatching {
                        context.startActivity(
                            Intent(android.provider.AlarmClock.ACTION_SET_TIMER)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                onUnlock = { showLock = false }
            )
        }

        // Liquid Glass Quick Center over blurred wallpaper + blurred Home Screen
        AnimatedVisibility(visible = showCc, enter = fadeIn(), exit = fadeOut()) {
            ControlCenterView(
                lockState = lockState,
                onUpdateLockState = { lockState = it },
                torchOn = torchOn,
                onToggleTorch = {
                    val next = !torchOn
                    if (toggleTorchSafe(context, next)) torchOn = next
                },
                onDismiss = { showCc = false }
            )
        }
    }
}

private fun Drawable.toBitmap128(): ImageBitmap {
    val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, 128, 128)
    draw(canvas)
    return bmp.asImageBitmap()
}
