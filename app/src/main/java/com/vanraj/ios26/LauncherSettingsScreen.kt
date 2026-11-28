package com.vanraj.ios26

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.ui.graphics.graphicsLayer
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

    var previewMode by remember { mutableStateOf("widget") } // "widget", "icons", "lock", "cc"
    var activeSection by remember { mutableStateOf("liquid") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0F))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2B1018), Color(0xFF6B1E14), Color(0xFF151924))))
                    .padding(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("iOS 26 Glass Launcher", color = Color.White, fontSize = 19.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                        Text("Select preview below & customize live", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontFamily = medFont)
                    }
                    Box(
                        modifier = Modifier.clip(CircleShape).background(Color(0xFF0A84FF)).clickable { onClose() }.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Done", color = Color.White, fontSize = 13.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Selectable Live Preview Mode Bar (Widget / App Icons / Lock Clock / Quick Center)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreviewTabChip("Widget", previewMode == "widget") { previewMode = "widget"; activeSection = "blur" }
                PreviewTabChip("App Icons", previewMode == "icons") { previewMode = "icons"; activeSection = "layout" }
                PreviewTabChip("Lock Clock", previewMode == "lock") { previewMode = "lock"; activeSection = "lock" }
                PreviewTabChip("Quick Center", previewMode == "cc") { previewMode = "cc"; activeSection = "liquid" }
            }

            // Dynamic Live Preview Stage (changes based on selected tab!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFFFFA952), Color(0xFFE76F51), Color(0xFF2A9D8F), Color(0xFF1D3557)))
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                when (previewMode) {
                    "widget" -> {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            LiquidGlassSurface(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                cornerRadius = 24.dp,
                                glassAlpha = lockState.glassAlpha,
                                borderAlpha = lockState.borderAlpha
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("KOLKATA", color = Color.White.copy(0.88f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("12:15", color = Color.White, fontSize = 36.sp, fontFamily = clockFont, fontWeight = FontWeight.Bold)
                                    Text("Blur ${lockState.widgetBlurDp.toInt()}dp", color = Color.White.copy(0.82f), fontSize = 10.sp)
                                }
                            }
                            LiquidGlassSurface(
                                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                                cornerRadius = 24.dp,
                                glassAlpha = lockState.glassAlpha,
                                borderAlpha = lockState.borderAlpha
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Mehsana • 23°", color = Color.White, fontSize = 14.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                                    Text("Waterdrop ${(lockState.waterdropStrength * 100).toInt()}%", color = Color.White.copy(0.90f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Drop ${(lockState.waterdropIntensity * 100).toInt()}% • Rim ${(lockState.waterdropRefraction * 100).toInt()}%", color = Color.White.copy(0.78f), fontSize = 10.sp)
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
                            // Home Icons live size preview
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                val sampleApps = apps.take(2)
                                if (sampleApps.isNotEmpty()) {
                                    sampleApps.forEach { app ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Image(
                                                bitmap = app.icon, contentDescription = app.name, contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(previewHomeSize).clip(RoundedCornerShape((previewHomeSize.value * 0.24f).dp))
                                            )
                                            if (lockState.showAppLabels) {
                                                Text(app.name, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(previewHomeSize + 8.dp))
                                            }
                                        }
                                    }
                                } else {
                                    listOf(Color(0xFF0A84FF) to "Mail", Color(0xFF34C759) to "Phone").forEach { (c, n) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.size(previewHomeSize).clip(RoundedCornerShape((previewHomeSize.value * 0.24f).dp)).background(c))
                                            if (lockState.showAppLabels) Text(n, color = Color.White, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }

                            // App Library folder live size preview
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LiquidGlassSurface(
                                    modifier = Modifier.size(96.dp),
                                    cornerRadius = 22.dp,
                                    glassAlpha = lockState.glassAlpha,
                                    borderAlpha = lockState.borderAlpha
                                ) {
                                    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                        val libIcons = apps.drop(2).take(4)
                                        for (r in 0..1) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                for (c in 0..1) {
                                                    val idx = r * 2 + c
                                                    val item = libIcons.getOrNull(idx)
                                                    if (item != null) {
                                                        Image(
                                                            bitmap = item.icon, contentDescription = null, contentScale = ContentScale.Crop,
                                                            modifier = Modifier.size(previewLibSize).clip(RoundedCornerShape((previewLibSize.value * 0.24f).dp))
                                                        )
                                                    } else {
                                                        Box(Modifier.size(previewLibSize).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(0.35f)))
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

                    "lock" -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "19:37",
                                fontFamily = clockFont,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = (lockState.clockSizeSp * 0.45f).coerceIn(32f, 82f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = lockState.clockScaleX.coerceIn(0.55f, 1.65f)
                                    scaleY = lockState.clockScaleY.coerceIn(0.60f, 2.20f)
                                }
                            )
                            if (lockState.depthEffectEnabled) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .fillMaxHeight(lockState.depthHeightFraction.coerceIn(0.15f, 0.70f))
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color(0xFF0B191E).copy(alpha = 0.72f))
                                            )
                                        )
                                )
                            }
                            Text(
                                text = if (lockState.depthEffectEnabled) "Depth ON • ${"%.1f".format(lockState.clockScaleX)}x / ${"%.1f".format(lockState.clockScaleY)}x" else "Depth OFF",
                                color = Color.White.copy(0.90f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                            )
                        }
                    }

                    else -> {
                        // Quick Center Live Waterdrop Preview
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight()
                                    .waterdropGlass(24.dp, lockState.glassAlpha, lockState.borderAlpha, lockState.waterdropIntensity),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.size(38.dp).waterdropGlass(19.dp, 0.16f, 0.45f, lockState.waterdropIntensity, Color(0xFF0A84FF).copy(0.8f)), contentAlignment = Alignment.Center) {
                                        Text("W", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(Modifier.size(38.dp).waterdropGlass(19.dp, 0.16f, 0.45f, lockState.waterdropIntensity, Color(0xFF30D158).copy(0.8f)), contentAlignment = Alignment.Center) {
                                        Text("B", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text("Strength ${(lockState.waterdropStrength * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.weight(0.75f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight().waterdropGlass(22.dp, lockState.glassAlpha, lockState.borderAlpha, lockState.waterdropIntensity),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight(0.62f).background(Color.White.copy(0.90f)))
                                    Text("☀", fontSize = 16.sp, modifier = Modifier.padding(bottom = 10.dp))
                                }
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight().waterdropGlass(22.dp, lockState.glassAlpha, lockState.borderAlpha, lockState.waterdropIntensity),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight(0.48f).background(Color.White.copy(0.90f)))
                                    Text("🔊", fontSize = 15.sp, modifier = Modifier.padding(bottom = 10.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Group 1: Lock Screen & Control Center
            SettingsCardGroup {
                SettingsRowItem("🔒", Color(0xFFFF453A), "Lock Screen & Depth Effect", "Clock size, width/height stretch & depth") {
                    previewMode = "lock"
                    activeSection = if (activeSection == "lock") "" else "lock"
                }
                if (activeSection == "lock") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Depth Effect", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Switch(lockState.depthEffectEnabled, { onUpdateLockState(lockState.copy(depthEffectEnabled = it)) })
                        }
                        Text("Clock Size (Nani - Moti): ${lockState.clockSizeSp.toInt()}sp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.clockSizeSp, { onUpdateLockState(lockState.copy(clockSizeSp = it.coerceIn(64f, 185f))) }, valueRange = 64f..185f)
                        Text("Clock Height (Chapati - Lambi): ${"%.2f".format(lockState.clockScaleY)}x", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.clockScaleY, { onUpdateLockState(lockState.copy(clockScaleY = it.coerceIn(0.60f, 2.20f))) }, valueRange = 0.60f..2.20f)
                        Text("Clock Width (Patari - Pahori): ${"%.2f".format(lockState.clockScaleX)}x", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.clockScaleX, { onUpdateLockState(lockState.copy(clockScaleX = it.coerceIn(0.55f, 1.65f))) }, valueRange = 0.55f..1.65f)
                        Text("Depth Overlap Height: ${(lockState.depthHeightFraction * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.depthHeightFraction, { onUpdateLockState(lockState.copy(depthHeightFraction = it.coerceIn(0.15f, 0.70f))) }, valueRange = 0.15f..0.70f)
                        Box(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A84FF)).clickable { onClose(); onOpenLockScreen() }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("Open Lock Screen Now", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                SettingsDivider()
                SettingsRowItem("🎛️", Color(0xFF34C759), "Control Center", "Open waterdrop Quick Center") {
                    previewMode = "cc"
                    onClose(); onOpenControlCenter()
                }
            }

            // Group 2: Liquid Glass (with Strong Waterdrop), Blur, App Icons & Library, Animation, Wallpaper
            SettingsCardGroup {
                SettingsRowItem("💧", Color(0xFF30B0C7), "Liquid Glass (Strong Waterdrop)", "Boost waterdrop strength up to 220%") {
                    if (previewMode != "cc") previewMode = "widget"
                    activeSection = if (activeSection == "liquid") "" else "liquid"
                }
                if (activeSection == "liquid") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Waterdrop Strength (Strong / Ultra): ${(lockState.waterdropStrength * 100).toInt()}%", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(lockState.waterdropStrength, { onUpdateLockState(lockState.copy(waterdropStrength = it.coerceIn(0.4f, 2.2f))) }, valueRange = 0.4f..2.2f)
                        Text("Waterdrop Intensity: ${(lockState.waterdropIntensity * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.waterdropIntensity, { onUpdateLockState(lockState.copy(waterdropIntensity = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                        Text("Droplet Lens Rim / Refraction: ${(lockState.waterdropRefraction * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.waterdropRefraction, { onUpdateLockState(lockState.copy(waterdropRefraction = it.coerceIn(0f, 1f))) }, valueRange = 0f..1f)
                        Text("Glass Transparency: ${(lockState.glassAlpha * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.glassAlpha, { onUpdateLockState(lockState.copy(glassAlpha = it.coerceIn(0.06f, 0.50f))) }, valueRange = 0.06f..0.50f)
                        Text("Border Glow: ${(lockState.borderAlpha * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.borderAlpha, { onUpdateLockState(lockState.copy(borderAlpha = it.coerceIn(0.15f, 0.95f))) }, valueRange = 0.15f..0.95f)
                    }
                }
                SettingsDivider()

                SettingsRowItem("🌫️", Color(0xFF0A84FF), "Blur Effect (Widgets & Background)", "Ultra-heavy blur up to 80dp") {
                    previewMode = "widget"
                    activeSection = if (activeSection == "blur") "" else "blur"
                }
                if (activeSection == "blur") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Widget & Folder Blur: ${lockState.widgetBlurDp.toInt()}dp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.widgetBlurDp, { onUpdateLockState(lockState.copy(widgetBlurDp = it.coerceIn(0f, 80f))) }, valueRange = 0f..80f)
                        Text("Background / Quick Center Blur: ${lockState.backdropBlurDp.toInt()}dp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.backdropBlurDp, { onUpdateLockState(lockState.copy(backdropBlurDp = it.coerceIn(0f, 60f))) }, valueRange = 0f..60f)
                        Text("Lock Wallpaper Blur: ${lockState.lockBlurDp.toInt()}dp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.lockBlurDp, { onUpdateLockState(lockState.copy(lockBlurDp = it.coerceIn(0f, 50f))) }, valueRange = 0f..50f)
                        Text("Wallpaper Darkness: ${(lockState.wallpaperDimAlpha * 100).toInt()}%", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.wallpaperDimAlpha, { onUpdateLockState(lockState.copy(wallpaperDimAlpha = it.coerceIn(0f, 0.65f))) }, valueRange = 0f..0.65f)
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

                SettingsRowItem("🖼️", Color(0xFF5856D6), "System Wallpaper", "Change phone live/static wallpaper") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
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
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color(0xFF0A84FF) else Color(0xFF1D2028))
            .border(1.dp, if (selected) Color(0xFF64D2FF) else Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
    }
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(badgeColor), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 16.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
        }
        Text("›", color = Color.White.copy(alpha = 0.45f), fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}
