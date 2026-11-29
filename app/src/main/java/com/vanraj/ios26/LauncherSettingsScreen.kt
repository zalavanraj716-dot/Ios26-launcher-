package com.vanraj.ios26

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LauncherSettingsScreen(
    apps: List<HomeAppItem> = emptyList(),
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val semiFont = rememberIosTextFont(semiBold = true)
    val medFont = rememberIosTextFont(semiBold = false)
    val clockFont = rememberIosClockFont()
    val backdrop = LocalBackdropBlur.current

    var previewMode by remember { mutableStateOf("widget") }
    var activeSection by remember { mutableStateOf("blur") }
    val hasWall = remember(lockState.wallpaperVersion) { WallpaperStore.hasSavedWallpaper(context) }

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.savePickedWallpaper(context, uri)) {
            onUpdateLockState(lockState.copy(wallpaperVersion = lockState.wallpaperVersion + 1))
        }
    }

    val cutoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && WallpaperStore.saveCustomDepthCutout(context, uri)) {
            onUpdateLockState(lockState.copy(depthEffectEnabled = true, wallpaperVersion = lockState.wallpaperVersion + 1))
        }
    }

    val previewBgBlurDp = when (previewMode) {
        "lock" -> (lockState.lockBlurDp * 0.45f).coerceIn(0f, 28f)
        "widget" -> (lockState.todayBgBlurDp * 0.45f).coerceIn(0f, 32f)
        "cc" -> (lockState.ccWallpaperBlurDp * 0.45f).coerceIn(0f, 32f)
        else -> 0f
    }
    val previewCcTileBmp = if (lockState.ccTileBlurDp > 0.5f) backdrop.ccTileBlurred else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0F))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0B0F))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "iOS 26 Glass Launcher",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontFamily = semiFont,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (hasWall) "Live Preview Pinned" else "Pick Wallpaper for Blur & Depth",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontFamily = medFont
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0A84FF))
                            .clickable { onClose() }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Done",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = semiFont,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreviewTabChip("Widget", previewMode == "widget") { previewMode = "widget" }
                    PreviewTabChip("App Icons", previewMode == "icons") { previewMode = "icons" }
                    PreviewTabChip("Quick Center", previewMode == "cc") { previewMode = "cc" }
                    PreviewTabChip("Lock Clock", previewMode == "lock") { previewMode = "lock" }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(166.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (backdrop.wallpaper != null) {
                        Image(
                            bitmap = backdrop.wallpaper,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().blur(previewBgBlurDp.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(previewBgBlurDp.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFFFFA952),
                                            Color(0xFFE76F51),
                                            Color(0xFF2A9D8F),
                                            Color(0xFF1D3557)
                                        )
                                    )
                                )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = lockState.wallpaperDimAlpha.coerceIn(0f, 0.65f)))
                    )

                    Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                        when (previewMode) {
                            "lock" -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    GlassDigitalClockText(
                                        timeText = "00:43",
                                        lockState = lockState,
                                        scaleMultiplier = 0.46f
                                    )
                                    val depthLabel = if (lockState.depthEffectEnabled) "Depth ON" else "Depth OFF"
                                    Text(
                                        text = lockState.clockGlassStyle.uppercase() + " | " + depthLabel,
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }

                            "widget" -> {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LiquidGlassSurface(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        cornerRadius = 22.dp,
                                        glassAlpha = lockState.glassAlpha,
                                        borderAlpha = lockState.borderAlpha
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(10.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("KOLKATA", color = Color.White.copy(alpha = 0.88f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("12:45", color = Color.White, fontSize = 34.sp, fontFamily = clockFont, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Card " + lockState.widgetBlurDp.toInt().toString() + "dp",
                                                color = Color.White.copy(alpha = 0.84f),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    LiquidGlassSurface(
                                        modifier = Modifier.weight(1.1f).fillMaxHeight(),
                                        cornerRadius = 22.dp,
                                        glassAlpha = lockState.glassAlpha,
                                        borderAlpha = lockState.borderAlpha
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(12.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Mehsana 23", color = Color.White, fontSize = 14.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Drop " + (lockState.waterdropStrength * 100).toInt().toString() + "%",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "BG " + lockState.todayBgBlurDp.toInt().toString() + "dp",
                                                color = Color.White.copy(alpha = 0.82f),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }

                            "icons" -> {
                                val previewHomeSize = lockState.iconSizeDp.coerceIn(44f, 76f).dp
                                val previewLibSize = (lockState.appLibraryIconSizeDp * 0.62f).coerceIn(22f, 40f).dp
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        apps.take(2).forEach { app ->
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = app.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(previewHomeSize)
                                                        .clip(RoundedCornerShape((previewHomeSize.value * 0.24f).dp))
                                                )
                                                if (lockState.showAppLabels) {
                                                    Text(
                                                        text = app.name,
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.width(previewHomeSize + 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        LiquidGlassSurface(
                                            modifier = Modifier.size(92.dp),
                                            cornerRadius = 22.dp,
                                            glassAlpha = lockState.glassAlpha,
                                            borderAlpha = lockState.borderAlpha
                                        ) {
                                            Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                                val libIcons = apps.drop(2).take(4)
                                                for (r in 0..1) {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        for (c in 0..1) {
                                                            val item = libIcons.getOrNull(r * 2 + c)
                                                            if (item != null) {
                                                                Image(
                                                                    bitmap = item.icon,
                                                                    contentDescription = null,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier
                                                                        .size(previewLibSize)
                                                                        .clip(RoundedCornerShape((previewLibSize.value * 0.24f).dp))
                                                                )
                                                            } else {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(previewLibSize)
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                        .background(Color.White.copy(alpha = 0.35f))
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Text("Social", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            else -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (apps.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .fillMaxWidth()
                                                .blur((lockState.ccIconBlurDp * 0.45f).coerceIn(0f, 28f).dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            apps.take(4).forEach { app ->
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .waterdropGlass(
                                                    cornerRadius = 24.dp,
                                                    fillAlpha = lockState.glassAlpha,
                                                    borderAlpha = lockState.borderAlpha,
                                                    waterdropIntensity = lockState.waterdropIntensity,
                                                    backdropBitmap = previewCcTileBmp
                                                ),
                                            verticalArrangement = Arrangement.SpaceEvenly,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .waterdropGlass(
                                                            cornerRadius = 18.dp,
                                                            fillAlpha = 0.16f,
                                                            borderAlpha = 0.45f,
                                                            waterdropIntensity = lockState.waterdropIntensity,
                                                            tintColor = Color(0xFF0A84FF).copy(alpha = 0.82f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) { Text("W", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .waterdropGlass(
                                                            cornerRadius = 18.dp,
                                                            fillAlpha = 0.16f,
                                                            borderAlpha = 0.45f,
                                                            waterdropIntensity = lockState.waterdropIntensity,
                                                            tintColor = Color(0xFF30D158).copy(alpha = 0.82f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) { Text("B", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                                            }
                                            Text(
                                                text = "CC " + lockState.ccTileBlurDp.toInt().toString() + "dp",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.weight(0.75f).fillMaxHeight(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .waterdropGlass(
                                                        cornerRadius = 22.dp,
                                                        fillAlpha = lockState.glassAlpha,
                                                        borderAlpha = lockState.borderAlpha,
                                                        waterdropIntensity = lockState.waterdropIntensity,
                                                        backdropBitmap = previewCcTileBmp
                                                    ),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.62f).background(Color.White.copy(alpha = 0.90f)))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .waterdropGlass(
                                                        cornerRadius = 22.dp,
                                                        fillAlpha = lockState.glassAlpha,
                                                        borderAlpha = lockState.borderAlpha,
                                                        waterdropIntensity = lockState.waterdropIntensity,
                                                        backdropBitmap = previewCcTileBmp
                                                    ),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.48f).background(Color.White.copy(alpha = 0.90f)))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A84FF))
                            .clickable { wallpaperPicker.launch("image/*") }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (hasWall) "Change Blur/Depth Wallpaper" else "Pick Wallpaper (Blur + Depth)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.75f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF232732))
                            .clickable { cutoutPicker.launch("image/*") }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("PNG Cutout", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                SettingsCardGroup {
                    SettingsRowItem("L", Color(0xFFFF453A), "Lock Screen Watch & Depth Effect", "Jadi-Patari, Glass styles and Subject Depth") {
                        previewMode = "lock"
                        activeSection = if (activeSection == "lock") "" else "lock"
                    }
                    if (activeSection == "lock") {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Digital Watch Glass Style", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                clockGlassStyleOptions.forEach { (id, label) ->
                                    PreviewTabChip(label, lockState.clockGlassStyle == id) {
                                        onUpdateLockState(lockState.copy(clockGlassStyle = id))
                                    }
                                }
                            }
                            Text(
                                text = "Watch Thickness (Patari - Jadi): " + (lockState.clockThickness * 100).toInt().toString() + "%",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Slider(lockState.clockThickness, { onUpdateLockState(lockState.copy(clockThickness = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Depth Effect (Subject Over Watch)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Switch(lockState.depthEffectEnabled, { onUpdateLockState(lockState.copy(depthEffectEnabled = it)) })
                            }
                            if (lockState.depthEffectEnabled) {
                                Text(
                                    text = "Auto Depth Cutout Sensitivity: " + (lockState.depthSensitivity * 100).toInt().toString() + "%",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.sp
                                )
                                Slider(lockState.depthSensitivity, { onUpdateLockState(lockState.copy(depthSensitivity = it.coerceIn(0.05f, 1f))) }, valueRange = 0.05f..1f)
                                if (WallpaperStore.hasCustomCutout(context)) {
                                    Text(
                                        text = "Reset Custom PNG to Auto Depth",
                                        color = Color(0xFFFF453A),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            WallpaperStore.clearCustomDepthCutout(context)
                                            onUpdateLockState(lockState.copy(wallpaperVersion = lockState.wallpaperVersion + 1))
                                        }
                                    )
                                }
                            }

                            Text(
                                text = "Watch Size (Nani - Moti): " + lockState.clockSizeSp.toInt().toString() + "sp",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.clockSizeSp, { onUpdateLockState(lockState.copy(clockSizeSp = it.coerceIn(64f, 185f))) }, valueRange = 64f..185f)
                            Text(
                                text = "Watch Height (Chapati - Lambi): " + "%.2f".format(lockState.clockScaleY) + "x",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.clockScaleY, { onUpdateLockState(lockState.copy(clockScaleY = it.coerceIn(0.60f, 2.20f))) }, valueRange = 0.60f..2.20f)
                            Text(
                                text = "Watch Width (Patari - Pahori): " + "%.2f".format(lockState.clockScaleX) + "x",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.clockScaleX, { onUpdateLockState(lockState.copy(clockScaleX = it.coerceIn(0.55f, 1.65f))) }, valueRange = 0.55f..1.65f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0A84FF))
                                    .clickable { onClose(); onOpenLockScreen() }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("Open Lock Screen Now", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    SettingsDivider()
                    SettingsRowItem("C", Color(0xFF34C759), "Control Center", "Open waterdrop Quick Center") {
                        previewMode = "cc"; onClose(); onOpenControlCenter()
                    }
                }

                SettingsCardGroup {
                    SettingsRowItem("B", Color(0xFF0A84FF), "Blur Effect (All Separate Controls)", "Widgets BG, Widget Cards, CC Icons and Wallpaper") {
                        if (previewMode != "cc" && previewMode != "lock") previewMode = "widget"
                        activeSection = if (activeSection == "blur") "" else "blur"
                    }
                    if (activeSection == "blur") {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "1. Widget and Folder Inside Blur: " + lockState.widgetBlurDp.toInt().toString() + "dp",
                                color = Color(0xFF64D2FF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(lockState.widgetBlurDp, { previewMode = "widget"; onUpdateLockState(lockState.copy(widgetBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                            Text(
                                text = "2. Widgets Page Background Blur: " + lockState.todayBgBlurDp.toInt().toString() + "dp",
                                color = Color(0xFF64D2FF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(lockState.todayBgBlurDp, { previewMode = "widget"; onUpdateLockState(lockState.copy(todayBgBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                            Text(
                                text = "3. Quick Center Icons/Cards Inside Blur: " + lockState.ccTileBlurDp.toInt().toString() + "dp",
                                color = Color(0xFF30D158),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(lockState.ccTileBlurDp, { previewMode = "cc"; onUpdateLockState(lockState.copy(ccTileBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                            Text(
                                text = "4. Quick Center Behind Wallpaper Blur: " + lockState.ccWallpaperBlurDp.toInt().toString() + "dp",
                                color = Color(0xFFFFD60A),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(lockState.ccWallpaperBlurDp, { previewMode = "cc"; onUpdateLockState(lockState.copy(ccWallpaperBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                            Text(
                                text = "5. Quick Center Behind Home Icons Blur: " + lockState.ccIconBlurDp.toInt().toString() + "dp",
                                color = Color(0xFFFFD60A),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(lockState.ccIconBlurDp, { previewMode = "cc"; onUpdateLockState(lockState.copy(ccIconBlurDp = it.coerceIn(0f, 60f))) }, valueRange = 0f..60f)

                            Text(
                                text = "6. Lock Screen Wallpaper Blur: " + lockState.lockBlurDp.toInt().toString() + "dp",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.lockBlurDp, { previewMode = "lock"; onUpdateLockState(lockState.copy(lockBlurDp = it.coerceIn(0f, 60f))) }, valueRange = 0f..60f)

                            Text(
                                text = "Wallpaper Darkness: " + (lockState.wallpaperDimAlpha * 100).toInt().toString() + "%",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.wallpaperDimAlpha, { onUpdateLockState(lockState.copy(wallpaperDimAlpha = it.coerceIn(0f, 0.65f))) }, valueRange = 0f..0.65f)
                        }
                    }
                    SettingsDivider()

                    SettingsRowItem("W", Color(0xFF30B0C7), "Liquid Glass (Strong Waterdrop)", "Boost droplet sheen and rim up to 220%") {
                        if (previewMode != "cc") previewMode = "widget"
                        activeSection = if (activeSection == "liquid") "" else "liquid"
                    }
                    if (activeSection == "liquid") {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Waterdrop Strength: " + (lockState.waterdropStrength * 100).toInt().toString() + "%",
                                color = Color(0xFF64D2FF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(lockState.waterdropStrength, { onUpdateLockState(lockState.copy(waterdropStrength = it.coerceIn(0.4f, 2.2f))) }, valueRange = 0.4f..2.2f)
                            Text(
                                text = "Waterdrop Intensity: " + (lockState.waterdropIntensity * 100).toInt().toString() + "%",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.waterdropIntensity, { onUpdateLockState(lockState.copy(waterdropIntensity = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                            Text(
                                text = "Droplet Lens Rim: " + (lockState.waterdropRefraction * 100).toInt().toString() + "%",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.waterdropRefraction, { onUpdateLockState(lockState.copy(waterdropRefraction = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                            Text(
                                text = "Glass Transparency: " + (lockState.glassAlpha * 100).toInt().toString() + "%",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.glassAlpha, { onUpdateLockState(lockState.copy(glassAlpha = it.coerceIn(0.06f, 0.50f))) }, valueRange = 0.06f..0.50f)
                            Text(
                                text = "Border Glow: " + (lockState.borderAlpha * 100).toInt().toString() + "%",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.borderAlpha, { onUpdateLockState(lockState.copy(borderAlpha = it.coerceIn(0.15f, 0.95f))) }, valueRange = 0.15f..0.95f)
                        }
                    }
                    SettingsDivider()

                    SettingsRowItem("I", Color(0xFFFF2D55), "Layout and App Icons", "Home and App Library icon size plus labels") {
                        previewMode = "icons"
                        activeSection = if (activeSection == "layout") "" else "layout"
                    }
                    if (activeSection == "layout") {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Home Screen Icon Size: " + lockState.iconSizeDp.toInt().toString() + "dp",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.iconSizeDp, { previewMode = "icons"; onUpdateLockState(lockState.copy(iconSizeDp = it.coerceIn(44f, 76f))) }, valueRange = 44f..76f)
                            Text(
                                text = "App Library Icon Size: " + lockState.appLibraryIconSizeDp.toInt().toString() + "dp",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.appLibraryIconSizeDp, { previewMode = "icons"; onUpdateLockState(lockState.copy(appLibraryIconSizeDp = it.coerceIn(36f, 62f))) }, valueRange = 36f..62f)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Show App Labels", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Switch(lockState.showAppLabels, { previewMode = "icons"; onUpdateLockState(lockState.copy(showAppLabels = it)) })
                            }
                        }
                    }
                    SettingsDivider()

                    SettingsRowItem("A", Color(0xFFAF52DE), "Animation Speed", "Spring zoom smoothness") {
                        activeSection = if (activeSection == "anim") "" else "anim"
                    }
                    if (activeSection == "anim") {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Animation Speed: " + "%.1f".format(lockState.animationSpeed) + "x",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Slider(lockState.animationSpeed, { onUpdateLockState(lockState.copy(animationSpeed = it.coerceIn(0.6f, 1.6f))) }, valueRange = 0.6f..1.6f)
                        }
                    }
                    SettingsDivider()

                    SettingsRowItem("H", Color(0xFFFF375F), "Make Default Launcher", "Set iOS26Launcher as Home app") {
                        runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun PreviewTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color(0xFF0A84FF) else Color(0xFF1D2028))
            .border(1.dp, if (selected) Color(0xFF64D2FF) else Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsCardGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1A1C22))
    ) { content() }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(start = 58.dp))
}

@Composable
private fun SettingsRowItem(badge: String, badgeColor: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(text = badge, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
        }
        Text(text = ">", color = Color.White.copy(alpha = 0.45f), fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}
