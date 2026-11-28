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
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import kotlin.math.abs

data class HomeAppItem(val name: String, val pkg: String, val icon: ImageBitmap)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        enableEdgeToEdge()
        setContent { Ios26LauncherRoot() }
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
    var searchTrigger by remember { mutableIntStateOf(0) }
    var lockState by remember { mutableStateOf(LockCustomState(clockScaleY = 1.42f)) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            pm.queryIntentActivities(mainIntent, 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase() }
                .map { ri -> HomeAppItem(ri.loadLabel(pm).toString(), ri.activityInfo.packageName, ri.loadIcon(pm).toBitmap128()) }
        }
    }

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
                val px = (targetWallpaperBlurDp * context.resources.displayMetrics.density).toInt().coerceIn(0, 120)
                if (px > 0) {
                    activity.window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    activity.window.setBackgroundBlurRadius(px)
                    activity.window.attributes = activity.window.attributes.apply { blurBehindRadius = px }
                } else {
                    activity.window.setBackgroundBlurRadius(0)
                    activity.window.attributes = activity.window.attributes.apply { blurBehindRadius = 0 }
                    activity.window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }
    }

    val animatedHomeBlurDp by animateFloatAsState(
        targetValue = if (showCc) lockState.backdropBlurDp.coerceIn(0f, 40f) else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
        label = "homeBlur"
    )

    CompositionLocalProvider(LocalWaterdropIntensity provides lockState.waterdropIntensity) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = lockState.wallpaperDimAlpha.coerceIn(0f, 0.70f)))
        ) {
            AnimatedVisibility(
                visible = !showLock,
                enter = fadeIn(tween(220)) + scaleIn(animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.94f),
                exit = fadeOut(tween(180)) + scaleOut(animationSpec = tween(180), targetScale = 0.96f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(animatedHomeBlurDp.dp)
                        .pointerInput(showCc, homeOverlayOrWidgetOpen) {
                            if (showCc || homeOverlayOrWidgetOpen) return@pointerInput
                            val topZonePx = 155.dp.toPx()
                            val triggerPx = 42.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val startX = down.position.x
                                val startY = down.position.y
                                if (startY > topZonePx) return@awaitEachGesture
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val dx = change.position.x - startX
                                    val dy = change.position.y - startY
                                    if (abs(dx) > 26f && abs(dx) > abs(dy)) break
                                    if (dy > triggerPx && dy > abs(dx) * 1.25f) {
                                        change.consume()
                                        when {
                                            startX >= size.width * 0.55f -> showCc = true
                                            startX <= size.width * 0.32f -> showLock = true
                                            else -> searchTrigger++
                                        }
                                        break
                                    }
                                }
                            }
                        }
                ) {
                    HomeScreenView(
                        apps = apps,
                        lockState = lockState,
                        onUpdateLockState = { lockState = it },
                        onOpenLockScreen = { showLock = true },
                        onOpenControlCenter = { showCc = true },
                        onBackdropBlurRequested = { homeOverlayOrWidgetOpen = it },
                        searchTrigger = searchTrigger
                    )
                    if (showCc) {
                        Box(
                            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showLock,
                enter = slideInVertically(spring(0.88f, Spring.StiffnessMediumLow)) { -it / 5 } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(220)) { -it / 2 } + fadeOut(tween(180))
            ) {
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
                            context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    onOpenTimer = {
                        runCatching {
                            context.startActivity(Intent(android.provider.AlarmClock.ACTION_SET_TIMER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    onUnlock = { showLock = false }
                )
            }

            AnimatedVisibility(
                visible = showCc,
                enter = slideInVertically(spring(0.86f, Spring.StiffnessMediumLow)) { -it / 4 } + scaleIn(animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.94f) + fadeIn(tween(180)),
                exit = slideOutVertically(tween(200)) { -it / 4 } + scaleOut(animationSpec = tween(200), targetScale = 0.95f) + fadeOut(tween(160))
            ) {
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
}

private fun Drawable.toBitmap128(): ImageBitmap {
    val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, 128, 128)
    draw(canvas)
    return bmp.asImageBitmap()
}
