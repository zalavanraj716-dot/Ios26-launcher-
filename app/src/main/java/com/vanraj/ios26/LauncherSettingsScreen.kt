package com.vanraj.ios26

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LauncherSettingsScreen(
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val semiFont = rememberIosTextFont(semiBold = true)
    val medFont = rememberIosTextFont(semiBold = false)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner (matching Glass Launcher Settings image)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2B1018), Color(0xFF6B1E14), Color(0xFF151924))
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("iOS 26 Glass Launcher", color = Color.White, fontSize = 20.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                        Text("Liquid Glass • Depth Lock • Control Center", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, fontFamily = medFont)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0A84FF))
                            .clickable { onClose() }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Done", color = Color.White, fontSize = 13.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Live Waterdrop & Heavy Blur Preview Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFA952), Color(0xFFE76F51), Color(0xFF2A9D8F), Color(0xFF264653))
                        )
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 22.dp,
                    glassAlpha = lockState.glassAlpha,
                    borderAlpha = lockState.borderAlpha
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Live Liquid Glass Preview", color = Color.White, fontSize = 15.sp, fontFamily = semiFont, fontWeight = FontWeight.Bold)
                            Text(
                                "Blur ${lockState.widgetBlurDp.toInt()}dp • Drop ${(lockState.waterdropIntensity * 100).toInt()}% • Rim ${(lockState.waterdropRefraction * 100).toInt()}%",
                                color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp
                            )
                        }
                        Text("💧", fontSize = 26.sp)
                    }
                }
            }

            // Group 1: Lock Screen & Control Center quick launchers
            SettingsCardGroup {
                SettingsRowItem("🔒", Color(0xFFFF453A), "Lock Screen & Depth Effect", "Customize clock size, stretch & depth") {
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
                        ) {
                            Text("Preview Lock Screen Now", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                SettingsDivider()
                SettingsRowItem("🎛️", Color(0xFF34C759), "Control Center", "Open waterdrop Quick Center") {
                    onClose(); onOpenControlCenter()
                }
            }

            // Group 2: Liquid Glass, Heavy Blur, Layout, Animation, Default Launcher
            SettingsCardGroup {
                SettingsRowItem("💧", Color(0xFF30B0C7), "Liquid Glass (Waterdrop)", "Adjust droplet sheen & optical lens rim") {
                    activeSection = if (activeSection == "liquid") "" else "liquid"
                }
                if (activeSection == "liquid") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

                SettingsRowItem("📐", Color(0xFFFF2D55), "Layout & App Icons", "Resize icons (nana-mota) & labels") {
                    activeSection = if (activeSection == "layout") "" else "layout"
                }
                if (activeSection == "layout") {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("App Icon Size: ${lockState.iconSizeDp.toInt()}dp", color = Color.White.copy(0.85f), fontSize = 12.sp)
                        Slider(lockState.iconSizeDp, { onUpdateLockState(lockState.copy(iconSizeDp = it.coerceIn(44f, 76f))) }, valueRange = 44f..76f)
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
private fun SettingsRowItem(emoji: String, badgeColor: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 16.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
        }
        Text("›", color = Color.White.copy(alpha = 0.45f), fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}
