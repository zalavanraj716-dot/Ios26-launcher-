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

    var previewMode by remember { mutableStateOf("lock") }
    var activeSection by remember { mutableStateOf("lock") }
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

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0A0B0F)).statusBarsPadding().navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2B1018), Color(0xFF6B1E14), Color(0xFF151924)))).padding(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("iOS 26 Glass Launcher", color = Color.White, fontSize = 19.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                        Text(if (hasWall) "Real Blur + Depth Wallpaper Active" else "Pick Wallpaper below for Real Blur & Depth", color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp, fontFamily = medFont)
                    }
                    Box(modifier = Modifier.clip(CircleShape).background(Color(0xFF0A84FF)).clickable { onClose() }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("Done", color = Color.White, fontSize = 13.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 1-Tap Wallpaper Picker for Real Per-Widget Blur & Auto Depth Effect
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.weight(1.25f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF0A84FF)).clickable { wallpaperPicker.launch("image/*") }.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (hasWall) "Change Blur/Depth Wallpaper" else "Pick Wallpaper (Real Blur + Depth)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier.weight(0.75f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF232732)).clickable { cutoutPicker.launch("image/*") }.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("PNG Cutout", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Selectable Live Preview Tabs
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PreviewTabChip("Lock Clock", previewMode == "lock") { previewMode = "lock"; activeSection = "lock" }
                PreviewTabChip("Widget", previewMode == "widget") { previewMode = "widget"; activeSection = "blur" }
                PreviewTabChip("App Icons", previewMode == "icons") { previewMode = "icons"; activeSection = "layout" }
                PreviewTabChip("Quick Center", previewMode == "cc") { previewMode = "cc"; activeSection = "liquid" }
            }

            // Live Preview Stage
            Box(
                modifier = Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFA952), Color(0xFFE76F51), Color(0xFF2A9D8F), Color(0xFF1D3557))))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                when (previewMode) {
                    "lock" -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            GlassDigitalClockText(timeText = "00:43", lockState = lockState, scaleMultiplier = 0.48f)
                            Text(
                                text = "${lockState.clockGlassStyle.uppercase()} • Thick ${(lockState.clockThickness * 100).toInt()}%",
                                color = Color.White.copy(0.92f), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    "widget" -> {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            LiquidGlassSurface(Modifier.weight(1f).fillMaxHeight(), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha) {
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("KOLKATA", color = Color.White.copy(0.88f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("12:45", color = Color.White, fontSize = 36.sp, fontFamily = clockFont, fontWeight = FontWeight.Bold)
                                    Text("Card ${lockState.widgetBlurDp.toInt()}dp • BG ${lockState.todayBgBlurDp.toInt()}dp", color = Color.White.copy(0.84f), fontSize = 9.sp)
                                }
                            }
                            LiquidGlassSurface(Modifier.weight(1.1f).fillMaxHeight(), 24.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha) {
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Text("Mehsana • 23°", color = Color.White, fontSize = 14.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                                    Text("Waterdrop ${(lockState.waterdropStrength * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("CC Wall ${lockState.ccWallpaperBlurDp.toInt()}dp • Icons ${lockState.ccIconBlurDp.toInt()}dp", color = Color.White.copy(0.80f), fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    "icons" -> {
                        val previewHomeSize = lockState.iconSizeDp.coerceIn(44f, 76f).dp
                        val previewLibSize = (lockState.appLibraryIconSizeDp * 0.62f).coerceIn(22f, 40f).dp
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                apps.take(2).forEach { app ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Image(bitmap = app.icon, contentDescription = app.name, contentScale = ContentScale.Crop, modifier = Modifier.size(previewHomeSize).clip(RoundedCornerShape((previewHomeSize.value * 0.24f).dp)))
                                        if (lockState.showAppLabels) Text(app.name, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(previewHomeSize + 8.dp))
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LiquidGlassSurface(Modifier.size(96.dp), 22.dp, lockState.glassAlpha, borderAlpha = lockState.borderAlpha) {
                                    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                        val libIcons = apps.drop(2).take(4)
                                        for (r in 0..1) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                for (c in 0..1) {
                                                    val item = libIcons.getOrNull(r * 2 + c)
                                                    if (item != null) Image(bitmap = item.icon, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(previewLibSize).clip(RoundedCornerShape((previewLibSize.value * 0.24f).dp)))
                                                    else Box(Modifier.size(previewLibSize).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(0.35f)))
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
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight().waterdropGlass(24.dp, lockState.glassAlpha, lockState.borderAlpha, lockState.waterdropIntensity),
                                verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.size(38.dp).waterdropGlass(19.dp, 0.16f, 0.45f, lockState.waterdropIntensity, Color(0xFF0A84FF).copy(0.8f)), contentAlignment = Alignment.Center) { Text("W", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                                    Box(Modifier.size(38.dp).waterdropGlass(19.dp, 0.16f, 0.45f, lockState.waterdropIntensity, Color(0xFF30D158).copy(0.8f)), contentAlignment = Alignment.Center) { Text("B", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                                }
                                Text("Tile Blur ${lockState.ccTileBlurDp.toInt()}dp", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.weight(0.75f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.weight(1f).fillMaxHeight().waterdropGlass(22.dp, lockState.glassAlpha, lockState.borderAlpha, lockState.waterdropIntensity), contentAlignment = Alignment.BottomCenter) {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight(0.62f).background(Color.White.copy(0.90f)))
                                    Text("☀", fontSize = 16.sp, modifier = Modifier.padding(bottom = 10.dp))
                                }
                                Box(Modifier.weight(1f).fillMaxHeight().waterdropGlass(22.dp, lockState.glassAlpha, lockState.borderAlpha, lockState.waterdropIntensity), contentAlignment = Alignment.BottomCenter) {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight(0.48f).background(Color.White.copy(0.90f)))
                                    Text("🔊", fontSize = 15.sp, modifier = Modifier.padding(bottom = 10.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Group 1: Lock Screen Watch Styles, Thickness & Depth Effect
            SettingsCardGroup {
                SettingsRowItem("🔒", Color(0xFFFF453A), "Lock Screen Watch & Depth Effect", "Jadi-Patari, Glass styles & Subject Depth") {
                    previewMode = "lock"
                    activeSection = if (activeSection == "lock") "" else "lock"
                }
                if (activeSection == "lock") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Digital Watch Glass Style", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            clockGlassStyleOptions.forEach { (id, label) ->
                                PreviewTabChip(label, lockState.clockGlassStyle == id) {
                                    onUpdateLockState(lockState.copy(clockGlassStyle = id))
                                }
                            }
                        }
                        Text("Watch Thickness (Patari - Jadi): ${(lockState.clockThickness * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Slider(lockState.clockThickness, { onUpdateLockState(lockState.copy(clockThickness = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Depth Effect (Subject Over Watch)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Switch(lockState.depthEffectEnabled, { onUpdateLockState(lockState.copy(depthEffectEnabled = it)) })
                        }
                        if (lockState.depthEffectEnabled) {
                            Text("Auto Depth Cutout Sensitivity: ${(lockState.depthSensitivity * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                            Slider(lockState.depthSensitivity, { onUpdateLockState(lockState.copy(depthSensitivity = it.coerceIn(0.05f, 1f))) }, valueRange = 0.05f..1f)
                            if (WallpaperStore.hasCustomCutout(context)) {
                                Text("Reset Custom PNG to Auto Depth", color = Color(0xFFFF453A), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                                    WallpaperStore.clearCustomDepthCutout(context)
                                    onUpdateLockState(lockState.copy(wallpaperVersion = lockState.wallpaperVersion + 1))
                                })
                            }
                        }

                        Text("Watch Size (Nani - Moti): ${lockState.clockSizeSp.toInt()}sp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.clockSizeSp, { onUpdateLockState(lockState.copy(clockSizeSp = it.coerceIn(64f, 185f))) }, valueRange = 64f..185f)
                        Text("Watch Height (Chapati - Lambi): ${"%.2f".format(lockState.clockScaleY)}x", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.clockScaleY, { onUpdateLockState(lockState.copy(clockScaleY = it.coerceIn(0.60f, 2.20f))) }, valueRange = 0.60f..2.20f)
                        Text("Watch Width (Patari - Pahori): ${"%.2f".format(lockState.clockScaleX)}x", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.clockScaleX, { onUpdateLockState(lockState.copy(clockScaleX = it.coerceIn(0.55f, 1.65f))) }, valueRange = 0.55f..1.65f)
                        Box(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A84FF)).clickable { onClose(); onOpenLockScreen() }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("Open Lock Screen Now", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                SettingsDivider()
                SettingsRowItem("🎛️", Color(0xFF34C759), "Control Center", "Open waterdrop Quick Center") {
                    previewMode = "cc"; onClose(); onOpenControlCenter()
                }
            }

            // Group 2: Separate Blur Controls, Strong Waterdrop, Layout, System
            SettingsCardGroup {
                SettingsRowItem("🌫️", Color(0xFF0A84FF), "Blur Effect (All Separate Controls)", "Widgets BG, Widget Cards, CC Icons & Wallpaper") {
                    previewMode = "widget"
                    activeSection = if (activeSection == "blur") "" else "blur"
                }
                if (activeSection == "blur") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("1. Widget & Folder Inside Blur: ${lockState.widgetBlurDp.toInt()}dp", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.widgetBlurDp, { onUpdateLockState(lockState.copy(widgetBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                        Text("2. Widgets Page Background Blur: ${lockState.todayBgBlurDp.toInt()}dp", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.todayBgBlurDp, { onUpdateLockState(lockState.copy(todayBgBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                        Text("3. Quick Center Icons/Cards Inside Blur: ${lockState.ccTileBlurDp.toInt()}dp", color = Color(0xFF30D158), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.ccTileBlurDp, { onUpdateLockState(lockState.copy(ccTileBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                        Text("4. Quick Center Behind -> Wallpaper Blur: ${lockState.ccWallpaperBlurDp.toInt()}dp", color = Color(0xFFFFD60A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.ccWallpaperBlurDp, { onUpdateLockState(lockState.copy(ccWallpaperBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)

                        Text("5. Quick Center Behind -> Home Icons Blur: ${lockState.ccIconBlurDp.toInt()}dp", color = Color(0xFFFFD60A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.ccIconBlurDp, { onUpdateLockState(lockState.copy(ccIconBlurDp = it.coerceIn(0f, 60f))) }, valueRange = 0f..60f)

                        Text("6. Lock Screen Wallpaper Blur: ${lockState.lockBlurDp.toInt()}dp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.lockBlurDp, { onUpdateLockState(lockState.copy(lockBlurDp = it.coerceIn(0f, 60f))) }, valueRange = 0f..60f)

                        Text("Wallpaper Darkness: ${(lockState.wallpaperDimAlpha * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.wallpaperDimAlpha, { onUpdateLockState(lockState.copy(wallpaperDimAlpha = it.coerceIn(0f, 0.65f))) }, valueRange = 0f..0.65f)
                    }
                }
                SettingsDivider()

                SettingsRowItem("💧", Color(0xFF30B0C7), "Liquid Glass (Strong Waterdrop)", "Boost droplet sheen & rim up to 220%") {
                    if (previewMode != "cc") previewMode = "widget"
                    activeSection = if (activeSection == "liquid") "" else "liquid"
                }
                if (activeSection == "liquid") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Waterdrop Strength: ${(lockState.waterdropStrength * 100).toInt()}%", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.waterdropStrength, { onUpdateLockState(lockState.copy(waterdropStrength = it.coerceIn(0.4f, 2.2f))) }, valueRange = 0.4f..2.2f)
                        Text("Waterdrop Intensity: ${(lockState.waterdropIntensity * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.waterdropIntensity, { onUpdateLockState(lockState.copy(waterdropIntensity = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                        Text("Droplet Lens Rim: ${(lockState.waterdropRefraction * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.waterdropRefraction, { onUpdateLockState(lockState.copy(waterdropRefraction = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                        Text("Glass Transparency: ${(lockState.glassAlpha * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.glassAlpha, { onUpdateLockState(lockState.copy(glassAlpha = it.coerceIn(0.06f, 0.50f))) }, valueRange = 0.06f..0.50f)
                        Text("Border Glow: ${(lockState.borderAlpha * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.borderAlpha, { onUpdateLockState(lockState.copy(borderAlpha = it.coerceIn(0.15f, 0.95f))) }, valueRange = 0.15f..0.95f)
                    }
                }
                SettingsDivider()

                SettingsRowItem("📐", Color(0xFFFF2D55), "Layout & App Icons", "Home & App Library icon size + labels") {
                    previewMode = "icons"
                    activeSection = if (activeSection == "layout") "" else "layout"
                }
                if (activeSection == "layout") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Home Screen Icon Size: ${lockState.iconSizeDp.toInt()}dp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.iconSizeDp, { onUpdateLockState(lockState.copy(iconSizeDp = it.coerceIn(44f, 76f))) }, valueRange = 44f..76f)
                        Text("App Library Icon Size: ${lockState.appLibraryIconSizeDp.toInt()}dp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.appLibraryIconSizeDp, { onUpdateLockState(lockState.copy(appLibraryIconSizeDp = it.coerceIn(36f, 62f))) }, valueRange = 36f..62f)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Show App Labels", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Switch(lockState.showAppLabels, { onUpdateLockState(lockState.copy(showAppLabels = it)) })
                        }
                    }
                }
                SettingsDivider()

                SettingsRowItem("✨", Color(0xFFAF52DE), "Animation Speed", "Spring zoom smoothness") {
                    activeSection = if (activeSection == "anim") "" else "anim"
                }
                if (activeSection == "anim") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Animation Speed: ${"%.1f".format(lockState.animationSpeed)}x", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.animationSpeed, { onUpdateLockState(lockState.copy(animationSpeed = it.coerceIn(0.6f, 1.6f))) }, valueRange = 0.6f..1.6f)
                    }
                }
                SettingsDivider()

                SettingsRowItem("🏠", Color(0xFFFF375F), "Make Default Launcher", "Set iOS26Launcher as Home app") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PreviewTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(CircleShape)
            .background(if (selected) Color(0xFF0A84FF) else Color(0xFF1D2028))
            .border(1.dp, if (selected) Color(0xFF64D2FF) else Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1) }
}

@Composable
private fun SettingsCardGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF1A1C22))) { content() }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(start = 58.dp))
}

@Composable
private fun SettingsRowItem(emoji: String, badgeColor: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(badgeColor), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 16.sp) }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
        }
        Text("›", color = Color.White.copy(alpha = 0.45f), fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}
