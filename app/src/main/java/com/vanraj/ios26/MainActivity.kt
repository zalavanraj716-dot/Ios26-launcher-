package com.vanraj.ios26

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class HomeAppItem(
    val name: String,
    val pkg: String,
    val icon: ImageBitmap,
    val category: String = "Other"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)

        val prefs = LauncherPrefs.load(this)
        if (prefs.enableRealLockScreen) {
            IosLockScreenService.start(this)
        }
        if (intent?.getBooleanExtra("extra_show_lock", false) == true) {
            LockScreenBus.armLockScreen()
        }

        enableEdgeToEdge()
        setContent { Ios26LauncherRoot() }
    }
}

@Composable
fun Ios26LauncherRoot() {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<HomeAppItem>>(emptyList()) }
    var showLock by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var homeOverlayOrWidgetOpen by remember { mutableStateOf(false) }
    var searchTrigger by remember { mutableIntStateOf(0) }
    var lockUnlockProgress by remember { mutableFloatStateOf(0f) }
    var lockState by remember { mutableStateOf(LauncherPrefs.load(context)) }

    val lockBusTick = LockScreenBus.lockTrigger.intValue
    LaunchedEffect(lockBusTick) {
        if (lockBusTick > 0) {
            showSettings = false
            showLock = true
        }
    }

    val unlockBusTick = LockScreenBus.unlockTrigger.intValue
    LaunchedEffect(unlockBusTick) {
        if (unlockBusTick > 0) {
            showLock = false
        }
    }

    var pendingPickTarget by remember { mutableStateOf(WallpaperTarget.LOCK) }
    var cropPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var rootW by remember { mutableFloatStateOf(1f) }
    var rootH by remember { mutableFloatStateOf(1f) }

    var rawLockBmp by remember { mutableStateOf<Bitmap?>(null) }
    var rawHomeBmp by remember { mutableStateOf<Bitmap?>(null) }
    var lockWallImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var homeWallImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var widgetBlurredImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var ccTileBlurredImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var depthCutoutImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var lockClockBlurredImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var homeBgBlurredImage by remember { mutableStateOf<ImageBitmap?>(null) }

    val updateState: (LockCustomState) -> Unit = { next ->
        lockState = next
        LauncherPrefs.save(context, next)
    }

    val globalWallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { WallpaperStore.decodePreviewBitmap(context, uri) }
                if (decoded != null) cropPreviewBitmap = decoded
            }
        }
    }

    val requestPickWallpaper: (WallpaperTarget) -> Unit = { target ->
        pendingPickTarget = target
        globalWallpaperPicker.launch("image/*")
    }

    LaunchedEffect(lockState.lockWallpaperVersion, lockState.wallpaperVersion) {
        val loaded = withContext(Dispatchers.IO) { WallpaperStore.loadLockWallpaperBitmap(context) }
        rawLockBmp = loaded
        lockWallImage = loaded?.asImageBitmap()
    }

    LaunchedEffect(lockState.homeWallpaperVersion, lockState.wallpaperVersion) {
        val loaded = withContext(Dispatchers.IO) { WallpaperStore.loadHomeWallpaperBitmap(context) }
        rawHomeBmp = loaded
        homeWallImage = loaded?.asImageBitmap()
    }

    LaunchedEffect(rawHomeBmp, lockState.widgetBlurDp.toInt()) {
        val src = rawHomeBmp
        widgetBlurredImage = if (src != null && lockState.widgetBlurDp > 0.5f) {
            withContext(Dispatchers.Default) { WallpaperStore.createBlurredBitmap(src, lockState.widgetBlurDp).asImageBitmap() }
        } else null
    }

    LaunchedEffect(rawHomeBmp, lockState.todayBgBlurDp.toInt(), lockState.ccWallpaperBlurDp.toInt()) {
        val src = rawHomeBmp
        val r = maxOf(lockState.todayBgBlurDp, lockState.ccWallpaperBlurDp)
        homeBgBlurredImage = if (src != null && r > 0.5f) {
            withContext(Dispatchers.Default) { WallpaperStore.createBlurredBitmap(src, r).asImageBitmap() }
        } else null
    }

    LaunchedEffect(rawHomeBmp, lockState.ccTileBlurDp.toInt()) {
        val src = rawHomeBmp
        ccTileBlurredImage = if (src != null && lockState.ccTileBlurDp > 0.5f) {
            withContext(Dispatchers.Default) { WallpaperStore.createBlurredBitmap(src, lockState.ccTileBlurDp).asImageBitmap() }
        } else null
    }

    LaunchedEffect(rawLockBmp, lockState.clockBehindBlurDp.toInt()) {
        val src = rawLockBmp
        lockClockBlurredImage = if (src != null && lockState.clockBehindBlurDp > 0.5f) {
            withContext(Dispatchers.Default) { WallpaperStore.createBlurredBitmap(src, lockState.clockBehindBlurDp).asImageBitmap() }
        } else null
    }

    LaunchedEffect(rawLockBmp, lockState.lockWallpaperVersion, lockState.depthEffectEnabled, (lockState.depthSensitivity * 20).toInt()) {
        if (!lockState.depthEffectEnabled) {
            depthCutoutImage = null
            return@LaunchedEffect
        }
        depthCutoutImage = withContext(Dispatchers.Default) {
            val custom = WallpaperStore.loadCustomCutoutBitmap(context)
            if (custom != null) custom.asImageBitmap()
            else rawLockBmp?.let { WallpaperStore.createBestDepthCutout(it, lockState.depthSensitivity).asImageBitmap() }
        }
    }

    val ccAnim = remember { Animatable(0f) }
    val ccOverscroll = remember { Animatable(0f) }
    val openDistPx = with(density) { 270.dp.toPx() }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            pm.queryIntentActivities(mainIntent, 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase() }
                .map { ri ->
                    val label = ri.loadLabel(pm).toString()
                    val pkg = ri.activityInfo.packageName
                    HomeAppItem(label, pkg, ri.loadIcon(pm).toBitmap160(), classifyIosCategory(ri, label, pkg))
                }
        }
    }

    val ccProgress = ccAnim.value.coerceIn(0f, 1f)
    val ccVisible = ccProgress > 0.005f || ccOverscroll.value != 0f

    val homeBgBlurTarget = when {
        showSettings || showLock -> 0f
        ccProgress > 0.005f -> lockState.ccWallpaperBlurDp * ccProgress
        homeOverlayOrWidgetOpen -> lockState.todayBgBlurDp
        else -> 0f
    }.coerceIn(0f, 80f)

    val smoothHomeBgBlur by animateFloatAsState(
        targetValue = homeBgBlurTarget,
        animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow),
        label = "smoothHomeBgBlur"
    )
    val liveHomeIconBlurDp = (lockState.ccIconBlurDp * ccProgress).coerceIn(0f, 60f)

    val systemBlurDp = if (showLock || homeWallImage != null) 0f else smoothHomeBgBlur
    LaunchedEffect(systemBlurDp.toInt()) {
        val activity = context as? Activity ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val px = (systemBlurDp * context.resources.displayMetrics.density).toInt().coerceIn(0, 150)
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

    val backdropData = remember(homeWallImage, lockWallImage, widgetBlurredImage, ccTileBlurredImage, lockClockBlurredImage, rootW, rootH) {
        BackdropBlurData(homeWallImage, lockWallImage, widgetBlurredImage, ccTileBlurredImage, lockClockBlurredImage, rootW, rootH)
    }

    CompositionLocalProvider(
        LocalWaterdropIntensity provides lockState.waterdropIntensity,
        LocalWaterdropRefraction provides lockState.waterdropRefraction,
        LocalWaterdropStrength provides lockState.waterdropStrength,
        LocalWidgetBlurDp provides lockState.widgetBlurDp,
        LocalBackdropBlur provides backdropData
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    rootW = coords.size.width.toFloat().coerceAtLeast(1f)
                    rootH = coords.size.height.toFloat().coerceAtLeast(1f)
                }
        ) {
            // Home Screen Wallpaper Layer (Pre-blurred alpha crossfade = <20% GPU instead of 99% live blur!)
            if (homeWallImage != null) {
                Image(
                    bitmap = homeWallImage!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                val blurFadeAlpha = (smoothHomeBgBlur / maxOf(lockState.todayBgBlurDp, lockState.ccWallpaperBlurDp, 12f)).coerceIn(0f, 1f)
                if (homeBgBlurredImage != null && blurFadeAlpha > 0.01f) {
                    Image(
                        bitmap = homeBgBlurredImage!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = blurFadeAlpha }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (!showLock) Color.Black.copy(alpha = lockState.wallpaperDimAlpha.coerceIn(0f, 0.70f)) else Color.Transparent)
            ) {
                AnimatedVisibility(
                    visible = !showLock && !showSettings,
                    enter = fadeIn(tween(240)) + scaleIn(
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow * lockState.animationSpeed),
                        initialScale = 0.92f
                    ),
                    exit = fadeOut(tween(150))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { val s = 1f - 0.03f * ccProgress; scaleX = s; scaleY = s; alpha = 1f - 0.28f * ccProgress }
                            .pointerInput(homeOverlayOrWidgetOpen, openDistPx) {
                                if (homeOverlayOrWidgetOpen) return@pointerInput
                                val topZonePx = 175.dp.toPx()
                                val triggerPx = 38.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    if (ccAnim.value > 0.05f) return@awaitEachGesture
                                    val startX = down.position.x
                                    val startY = down.position.y
                                    if (startY > topZonePx) return@awaitEachGesture

                                    val isRightCcZone = startX >= size.width * 0.52f
                                    var draggingCc = false

                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            if (draggingCc) {
                                                val shouldOpen = ccAnim.value > 0.24f
                                                scope.launch { ccOverscroll.animateTo(0f, spring(0.58f, Spring.StiffnessMediumLow)) }
                                                scope.launch { ccAnim.animateTo(if (shouldOpen) 1f else 0f, spring(0.82f, Spring.StiffnessMediumLow)) }
                                            }
                                            break
                                        }
                                        val dx = change.position.x - startX
                                        val dy = change.position.y - startY
                                        if (!draggingCc) {
                                            if (abs(dx) > 24f && abs(dx) > abs(dy)) break
                                            if (isRightCcZone && dy > 14f && dy > abs(dx) * 1.15f) {
                                                draggingCc = true
                                            } else if (!isRightCcZone && dy > triggerPx && dy > abs(dx) * 1.25f) {
                                                change.consume()
                                                if (startX <= size.width * 0.30f) showLock = true else searchTrigger++
                                                break
                                            }
                                        }
                                        if (draggingCc) {
                                            change.consume()
                                            val prog = (dy / openDistPx).coerceIn(0f, 1f)
                                            val over = if (dy > openDistPx) rubberBandOffset(dy - openDistPx, 95f) else 0f
                                            scope.launch { ccAnim.snapTo(prog) }
                                            scope.launch { ccOverscroll.snapTo(over) }
                                        }
                                    }
                                }
                            }
                    ) {
                        HomeScreenView(
                            apps = apps,
                            lockState = lockState,
                            onUpdateLockState = updateState,
                            onOpenLockScreen = { showLock = true },
                            onOpenControlCenter = { scope.launch { ccAnim.animateTo(1f, spring(0.82f, Spring.StiffnessMediumLow)) } },
                            onOpenSettings = { showSettings = true },
                            onBackdropBlurRequested = { homeOverlayOrWidgetOpen = it },
                            searchTrigger = searchTrigger
                        )
                        if (ccVisible) {
                            Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                                awaitPointerEventScope { while (true) { awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } }
                            })
                        }
                    }
                }

                // Clean Self-Contained Lock Screen (Opaque Lock Wallpaper + Watch + Crisp Depth Cutout + Waterdrop Passcode)
                AnimatedVisibility(
                    visible = showLock && !showSettings,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180))
                ) {
                    TallClockLockView(
                        lockState = lockState,
                        lockWallpaperBitmap = lockWallImage ?: homeWallImage,
                        lockClockBlurredBitmap = lockClockBlurredImage,
                        depthSubjectBitmap = depthCutoutImage,
                        onUpdateLockState = updateState,
                        onRequestPickWallpaper = requestPickWallpaper,
                        onUnlockProgressChanged = { lockUnlockProgress = it },
                        torchOn = torchOn,
                        onToggleTorch = { val next = !torchOn; if (toggleTorchSafe(context, next)) torchOn = next },
                        onOpenCalc = { runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                        onOpenTimer = { runCatching { context.startActivity(Intent(android.provider.AlarmClock.ACTION_SET_TIMER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                        onUnlock = { showLock = false }
                    )
                }

                if (ccVisible && !showSettings) {
                    ControlCenterView(
                        lockState = lockState,
                        onUpdateLockState = updateState,
                        torchOn = torchOn,
                        onToggleTorch = { val next = !torchOn; if (toggleTorchSafe(context, next)) torchOn = next },
                        progress = ccProgress,
                        overscrollPx = ccOverscroll.value,
                        onSwipeProgressDrag = { deltaY ->
                            val nextRaw = ccAnim.value * openDistPx + ccOverscroll.value + deltaY
                            if (nextRaw >= openDistPx) {
                                scope.launch { ccAnim.snapTo(1f) }
                                scope.launch { ccOverscroll.snapTo(rubberBandOffset(nextRaw - openDistPx, 95f)) }
                            } else {
                                scope.launch { ccOverscroll.snapTo(0f) }
                                scope.launch { ccAnim.snapTo((nextRaw / openDistPx).coerceIn(0f, 1f)) }
                            }
                        },
                        onSwipeProgressEnd = {
                            val keepOpen = ccAnim.value > 0.72f
                            scope.launch { ccOverscroll.animateTo(0f, spring(0.56f, Spring.StiffnessMediumLow)) }
                            scope.launch { ccAnim.animateTo(if (keepOpen) 1f else 0f, spring(0.84f, Spring.StiffnessMediumLow)) }
                        },
                        onOpenSettings = { showSettings = true },
                        onDismiss = {
                            scope.launch { ccOverscroll.snapTo(0f) }
                            scope.launch { ccAnim.animateTo(0f, spring(0.86f, Spring.StiffnessMediumLow)) }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showSettings,
                    enter = fadeIn(tween(220)) + scaleIn(spring(0.86f, Spring.StiffnessMediumLow), initialScale = 0.96f),
                    exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f)
                ) {
                    LauncherSettingsScreen(
                        apps = apps,
                        lockState = lockState,
                        depthSubjectBitmap = depthCutoutImage,
                        onUpdateLockState = updateState,
                        onRequestPickWallpaper = requestPickWallpaper,
                        onOpenLockScreen = { showLock = true },
                        onOpenControlCenter = { scope.launch { ccAnim.animateTo(1f, spring(0.82f, Spring.StiffnessMediumLow)) } },
                        onClose = { showSettings = false }
                    )
                }

                cropPreviewBitmap?.let { bmp ->
                    WallpaperCropDialog(
                        sourceBitmap = bmp,
                        initialTarget = pendingPickTarget,
                        lockState = lockState,
                        onCancel = { cropPreviewBitmap = null },
                        onConfirm = { cropped, target ->
                            cropPreviewBitmap = null
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    WallpaperStore.saveCroppedWallpaper(context, cropped, target)
                                }
                                if (ok) {
                                    val next = when (target) {
                                        WallpaperTarget.LOCK -> lockState.copy(depthEffectEnabled = true, lockWallpaperVersion = lockState.lockWallpaperVersion + 1)
                                        WallpaperTarget.HOME -> lockState.copy(homeWallpaperVersion = lockState.homeWallpaperVersion + 1)
                                        WallpaperTarget.BOTH -> lockState.copy(
                                            depthEffectEnabled = true,
                                            lockWallpaperVersion = lockState.lockWallpaperVersion + 1,
                                            homeWallpaperVersion = lockState.homeWallpaperVersion + 1
                                        )
                                    }
                                    updateState(next)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

private fun classifyIosCategory(ri: ResolveInfo, label: String, pkg: String): String {
    val s = "${label.lowercase()} ${pkg.lowercase()}"
    return when {
        listOf("whatsapp", "instagram", "facebook", "telegram", "snapchat", "messenger", "twitter", "discord", "dialer", "phone", "contacts", "messaging", "sms", "call", "meet", "zoom", "truecaller").any { s.contains(it) } -> "Social"
        listOf("chatgpt", "openai", "claude", "anthropic", "gemini", "bard", "gmail", "mail", "drive", "docs", "sheets", "calendar", "digilocker", "scanner", "notes", "keep", "office", "pdf", "notion", "todo").any { s.contains(it) } -> "AI & Productivity"
        listOf("youtube", "spotify", "music", "photos", "gallery", "camera", "pinterest", "netflix", "hotstar", "prime", "video", "player", "recorder", "audio", "diskwala", "mxplayer", "vlc").any { s.contains(it) } -> "Entertainment"
        listOf("chrome", "browser", "firefox", "opera", "brave", "googlequicksearchbox", "bhaskar", "news", "reddit", "quora", "wikipedia").any { s.contains(it) } -> "Browsers & News"
        listOf("vending", "play store", "galaxyapps", "store", "amazon", "flipkart", "myntra", "meesho", "swiggy", "zomato", "paytm", "phonepe", "gpay", "paisa", "bank", "upi", "shop").any { s.contains(it) } -> "Shopping & Finance"
        listOf("clock", "calc", "settings", "files", "myfiles", "zip", "termux", "controlcenter", "finelock", "goodlock", "launcher", "glass", "maps", "find", "easyshare", "share", "backup", "cleaner", "weather", "compass", "apk").any { s.contains(it) } -> "Utilities"
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
            when (ri.activityInfo.applicationInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> "Social"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> "AI & Productivity"
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> "Entertainment"
                ApplicationInfo.CATEGORY_NEWS -> "Browsers & News"
                ApplicationInfo.CATEGORY_GAME -> "Games"
                ApplicationInfo.CATEGORY_MAPS, ApplicationInfo.CATEGORY_ACCESSIBILITY -> "Utilities"
                else -> "Other"
            }
        }
        else -> "Other"
    }
}

private fun Drawable.toBitmap160(): ImageBitmap {
    val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, 160, 160)
    draw(canvas)
    return bmp.asImageBitmap()
}
