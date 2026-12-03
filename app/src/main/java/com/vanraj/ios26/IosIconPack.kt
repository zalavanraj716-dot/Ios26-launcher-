package com.vanraj.ios26

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

object ExtractedIosIconCache {
    private var glassIcon: ImageBitmap? = null
    private var glassChecked = false

    fun loadGlassAppIcon(context: Context): ImageBitmap? {
        if (glassChecked) return glassIcon
        glassChecked = true
        glassIcon = runCatching {
            context.assets.open("ios_icons/glass.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        return glassIcon
    }
}

private enum class SystemIosIconType {
    PHONE, MESSAGES, CAMERA, PHOTOS, SETTINGS, CLOCK, CALCULATOR,
    CONTACTS, CALENDAR, FILES, BROWSER, MAIL, MAPS, WEATHER,
    NOTES, RECORDER, STORE, COMPASS
}

private fun detectSystemIosIcon(app: HomeAppItem): SystemIosIconType? {
    val p = app.pkg.lowercase()
    val l = app.name.trim().lowercase()

    // STRICT SYSTEM-ONLY GATE: Never replace user-downloaded third-party apps!
    val knownCoreSystemPkgs = setOf(
        "com.android.vending",
        "com.google.android.gm",
        "com.google.android.apps.maps",
        "com.google.android.apps.photos",
        "com.google.android.apps.messaging",
        "com.google.android.dialer",
        "com.google.android.contacts",
        "com.google.android.calendar",
        "com.google.android.deskclock",
        "com.google.android.calculator",
        "com.google.android.keep",
        "com.google.android.apps.nbu.files",
        "com.android.chrome"
    )
    val hasSystemVendorPrefix = p.startsWith("com.android.") ||
        p.startsWith("com.sec.android.") ||
        p.startsWith("com.samsung.android.") ||
        p.startsWith("com.miui.") ||
        p.startsWith("com.coloros.") ||
        p.startsWith("com.oplus.") ||
        p.startsWith("com.vivo.") ||
        p.startsWith("com.oneplus.")

    val isSystemApp = !app.canUninstall || hasSystemVendorPrefix || p in knownCoreSystemPkgs
    if (!isSystemApp) return null

    // Extra guard: even preinstalled social/media partner apps keep their own logo
    val keepOwnLogo = listOf(
        "youtube", "facebook", "instagram", "whatsapp", "spotify", "netflix",
        "linkedin", "microsoft", "onedrive", "office", "outlook", "gemini",
        "drive", "docs", "sheets", "meet", "googlequicksearchbox"
    )
    if (keepOwnLogo.any { p.contains(it) }) return null

    return when {
        p.contains("dialer") || p.contains("incallui") || p == "com.android.phone" ||
            l == "phone" || l == "call" -> SystemIosIconType.PHONE

        p.contains("messaging") || p == "com.android.mms" ||
            l == "messages" || l == "messaging" -> SystemIosIconType.MESSAGES

        (p.contains("camera") && !p.contains("scanner")) ||
            l == "camera" -> SystemIosIconType.CAMERA

        p.contains("gallery") || p == "com.google.android.apps.photos" ||
            l == "gallery" || l == "photos" -> SystemIosIconType.PHOTOS

        p == "com.android.settings" || p.endsWith(".settings") ||
            l == "settings" -> SystemIosIconType.SETTINGS

        p.contains("deskclock") || p.contains("clockpackage") ||
            l == "clock" -> SystemIosIconType.CLOCK

        p.contains("calculator") || p.contains("popupcalculator") ||
            l == "calculator" -> SystemIosIconType.CALCULATOR

        p.contains(".contacts") || p == "com.android.contacts" ||
            l == "contacts" -> SystemIosIconType.CONTACTS

        p.contains(".calendar") || p == "com.android.calendar" ||
            l == "calendar" -> SystemIosIconType.CALENDAR

        p.contains("myfiles") || p.contains("documentsui") || p == "com.google.android.apps.nbu.files" ||
            l == "my files" || l == "files" -> SystemIosIconType.FILES

        p.contains("sbrowser") || p == "com.android.browser" || p == "com.android.chrome" ||
            l == "internet" || l == "samsung internet" || l == "chrome" -> SystemIosIconType.BROWSER

        p == "com.google.android.gm" || p.contains(".email") ||
            l == "gmail" || l == "email" || l == "mail" -> SystemIosIconType.MAIL

        p == "com.google.android.apps.maps" || l == "maps" -> SystemIosIconType.MAPS

        p.contains("weather") || l == "weather" -> SystemIosIconType.WEATHER

        p.contains("notes") || p == "com.google.android.keep" ||
            l == "notes" || l == "samsung notes" -> SystemIosIconType.NOTES

        p.contains("voicerecorder") || p.contains("soundrecorder") ||
            l == "voice recorder" || l == "recorder" -> SystemIosIconType.RECORDER

        p == "com.android.vending" || p.contains("samsungapps") ||
            l == "play store" || l == "galaxy store" -> SystemIosIconType.STORE

        p.contains("compass") || l == "compass" -> SystemIosIconType.COMPASS

        else -> null
    }
}

private fun sampleEdgeFillColor(bmp: ImageBitmap): Color {
    return runCatching {
        val w = bmp.width
        val h = bmp.height
        if (w < 8 || h < 8) return Color(0xFFF2F3F7)
        val px = IntArray(w * h)
        bmp.readPixels(px)
        val coords = listOf(
            (w / 2) to 2, (w / 2) to (h - 3),
            2 to (h / 2), (w - 3) to (h / 2),
            (w / 4) to 3, (w * 3 / 4) to 3
        )
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var cnt = 0L
        for ((x, y) in coords) {
            val c = px[y * w + x]
            if (((c ushr 24) and 0xFF) > 210) {
                rSum += (c ushr 16) and 0xFF
                gSum += (c ushr 8) and 0xFF
                bSum += c and 0xFF
                cnt++
            }
        }
        if (cnt > 0L) {
            Color(
                red = ((rSum / cnt).toInt()).coerceIn(0, 255),
                green = ((gSum / cnt).toInt()).coerceIn(0, 255),
                blue = ((bSum / cnt).toInt()).coerceIn(0, 255),
                alpha = 255
            )
        } else Color(0xFFF4F5F8)
    }.getOrDefault(Color(0xFFF4F5F8))
}

@Composable
fun IosAppIconView(
    app: HomeAppItem,
    size: Dp,
    useIphoneIcons: Boolean,
    modifier: Modifier = Modifier
) {
    val corner = (size.value * 0.228f).dp
    val shape = RoundedCornerShape(corner)
    val sysType = remember(app.pkg, app.name, app.canUninstall, useIphoneIcons) {
        if (useIphoneIcons) detectSystemIosIcon(app) else null
    }

    if (sysType != null) {
        SystemIphone27IconArt(type = sysType, size = size, shape = shape, modifier = modifier)
    } else {
        // Full-bleed bright iPhone squircle directly flush on wallpaper (zero gap, no dull dark shade)
        val iconBright = LocalIconBrightness.current
        val iconFilter = rememberVividBrightnessFilter(iconBright, 1.14f)
        val bgFill = remember(app.pkg, app.icon) { sampleEdgeFillColor(app.icon) }
        Box(
            modifier = modifier
                .size(size)
                .shadow(
                    elevation = 4.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.34f)
                )
                .clip(shape)
                .background(bgFill),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = app.name,
                contentScale = ContentScale.Crop,
                colorFilter = iconFilter,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.20f),
                            0.30f to Color.Transparent,
                            1.0f to Color.Transparent
                        )
                    )
            )
        }
    }
}

@Composable
private fun SystemIphone27IconArt(
    type: SystemIosIconType,
    size: Dp,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    val nowCal = remember { Calendar.getInstance() }
    val dayNum = remember { nowCal.get(Calendar.DAY_OF_MONTH).toString() }
    val dayName = remember {
        val days = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        days[(nowCal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    }
    val curHour = remember { nowCal.get(Calendar.HOUR) }
    val curMin = remember { nowCal.get(Calendar.MINUTE) }
    val curSec = remember { nowCal.get(Calendar.SECOND) }

    val iconBright = LocalIconBrightness.current
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.34f)
            )
            .clip(shape)
            .border(0.45.dp, Color.White.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            when (type) {
                SystemIosIconType.PHONE -> {
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color(0xFF73FF87), Color(0xFF2CD64B), Color(0xFF139F2F)),
                            start = Offset(w * 0.2f, 0f),
                            end = Offset(w * 0.8f, h)
                        )
                    )
                    drawCircle(
                        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), Offset(cx, h * 0.18f), w * 0.65f),
                        w * 0.65f, Offset(cx, h * 0.18f)
                    )
                    // Soft spatial shadow behind handset
                    drawPhoneHandset(cx, cy + h * 0.025f, w * 0.55f, Color.Black.copy(alpha = 0.18f))
                    drawPhoneHandset(cx, cy, w * 0.55f, Color.White)
                }

                SystemIosIconType.MESSAGES -> {
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color(0xFF72FF89), Color(0xFF2BD248), Color(0xFF149E2D)),
                            start = Offset(w * 0.2f, 0f),
                            end = Offset(w * 0.8f, h)
                        )
                    )
                    // Shadow + glossy speech bubble
                    drawOval(Color.Black.copy(alpha = 0.15f), Offset(w * 0.18f, h * 0.24f), Size(w * 0.64f, h * 0.49f))
                    drawOval(Color.White, Offset(w * 0.18f, h * 0.21f), Size(w * 0.64f, h * 0.49f))
                    val tail = Path().apply {
                        moveTo(w * 0.34f, h * 0.63f)
                        lineTo(w * 0.21f, h * 0.78f)
                        lineTo(w * 0.47f, h * 0.67f)
                        close()
                    }
                    drawPath(tail, Color.White)
                }

                SystemIosIconType.CAMERA -> {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xFFECEEF3), Color(0xFFC8CDD6), Color(0xFFA2A8B4)))
                    )
                    // Drop shadow
                    drawRoundRect(
                        Color.Black.copy(alpha = 0.22f),
                        Offset(w * 0.14f, h * 0.29f),
                        Size(w * 0.72f, h * 0.48f),
                        CornerRadius(w * 0.11f, w * 0.11f)
                    )
                    // Titanium camera chassis
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color(0xFF3A3E48), Color(0xFF1E2128))),
                        Offset(w * 0.14f, h * 0.26f),
                        Size(w * 0.72f, h * 0.49f),
                        CornerRadius(w * 0.11f, w * 0.11f)
                    )
                    // Top prism housing
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color(0xFF424752), Color(0xFF252830))),
                        Offset(w * 0.33f, h * 0.18f),
                        Size(w * 0.34f, h * 0.13f),
                        CornerRadius(w * 0.045f, w * 0.045f)
                    )
                    // Shutter knob & amber flash dot
                    drawRoundRect(Color(0xFF565B67), Offset(w * 0.20f, h * 0.22f), Size(w * 0.09f, h * 0.05f), CornerRadius(w * 0.02f, w * 0.02f))
                    drawCircle(Color(0xFFFFD60A), w * 0.033f, Offset(w * 0.75f, h * 0.36f))
                    // Multi-ring metallic & sapphire lens
                    drawCircle(Brush.linearGradient(listOf(Color(0xFFD5DAE3), Color(0xFF6B7280))), w * 0.19f, Offset(cx, h * 0.51f))
                    drawCircle(Color(0xFF10131A), w * 0.155f, Offset(cx, h * 0.51f))
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFF4387FF), Color(0xFF18367A), Color(0xFF0A1024)),
                            Offset(cx - w * 0.03f, h * 0.48f),
                            w * 0.125f
                        ),
                        w * 0.11f,
                        Offset(cx, h * 0.51f)
                    )
                    drawCircle(Color(0xFF9BE7FF).copy(alpha = 0.75f), w * 0.03f, Offset(cx - w * 0.04f, h * 0.47f))
                    drawCircle(Color(0xFFD2A8FF).copy(alpha = 0.45f), w * 0.018f, Offset(cx + w * 0.045f, h * 0.545f))
                }

                SystemIosIconType.PHOTOS -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3F5F9))))
                    val petalColors = listOf(
                        Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759),
                        Color(0xFF00C7BE), Color(0xFF007AFF), Color(0xFF5856D6), Color(0xFFAF52DE)
                    )
                    for (i in 0 until 8) {
                        rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(petalColors[i].copy(alpha = 0.94f), petalColors[i].copy(alpha = 0.72f))
                                ),
                                topLeft = Offset(cx - w * 0.092f, h * 0.11f),
                                size = Size(w * 0.184f, h * 0.33f),
                                cornerRadius = CornerRadius(w * 0.092f, w * 0.092f)
                            )
                        }
                    }
                    drawCircle(Color.White.copy(alpha = 0.95f), w * 0.065f, Offset(cx, cy))
                }

                SystemIosIconType.SETTINGS -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFDDE1E9), Color(0xFFA0A7B4), Color(0xFF757B87))))
                    // Outer dark bezel
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFF424752), Color(0xFF20232A))), w * 0.40f, Offset(cx, cy))
                    // 18 precision gear teeth around ring
                    for (i in 0 until 18) {
                        val ang = Math.toRadians(i * 20.0)
                        val r1 = w * 0.30f
                        val r2 = w * 0.38f
                        drawLine(
                            color = Color(0xFFE2E6EE),
                            start = Offset(cx + (cos(ang) * r1).toFloat(), cy + (sin(ang) * r1).toFloat()),
                            end = Offset(cx + (cos(ang) * r2).toFloat(), cy + (sin(ang) * r2).toFloat()),
                            strokeWidth = w * 0.042f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFCFD4DE), Color(0xFF8B92A0))), w * 0.31f, Offset(cx, cy), style = Stroke(width = w * 0.065f))
                    // Inner radial spokes
                    for (i in 0 until 6) {
                        val ang = Math.toRadians(i * 60.0)
                        drawLine(
                            color = Color(0xFFD7DCE6),
                            start = Offset(cx + (cos(ang) * w * 0.10f).toFloat(), cy + (sin(ang) * w * 0.10f).toFloat()),
                            end = Offset(cx + (cos(ang) * w * 0.27f).toFloat(), cy + (sin(ang) * w * 0.27f).toFloat()),
                            strokeWidth = w * 0.048f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFBFC5D0), Color(0xFF7B818E))), w * 0.15f, Offset(cx, cy))
                    drawCircle(Color(0xFF242830), w * 0.075f, Offset(cx, cy))
                }

                SystemIosIconType.CLOCK -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF24262C), Color(0xFF0E0F12))))
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF0F2F6))), w * 0.42f, Offset(cx, cy))
                    for (i in 0 until 12) {
                        val ang = Math.toRadians(i * 30.0 - 90.0)
                        val isCardinal = i % 3 == 0
                        val rOut = w * 0.37f
                        val rIn = if (isCardinal) w * 0.295f else w * 0.32f
                        drawLine(
                            color = Color(0xFF1A1B1E),
                            start = Offset(cx + (cos(ang) * rIn).toFloat(), cy + (sin(ang) * rIn).toFloat()),
                            end = Offset(cx + (cos(ang) * rOut).toFloat(), cy + (sin(ang) * rOut).toFloat()),
                            strokeWidth = if (isCardinal) w * 0.032f else w * 0.018f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Real current-time hour, minute, and orange second hands
                    val hAng = Math.toRadians((curHour + curMin / 60.0) * 30.0 - 90.0)
                    val mAng = Math.toRadians(curMin * 6.0 - 90.0)
                    val sAng = Math.toRadians(curSec * 6.0 - 90.0)
                    drawLine(
                        Color(0xFF16171A), Offset(cx, cy),
                        Offset(cx + (cos(hAng) * w * 0.20f).toFloat(), cy + (sin(hAng) * w * 0.20f).toFloat()),
                        w * 0.042f, StrokeCap.Round
                    )
                    drawLine(
                        Color(0xFF16171A), Offset(cx, cy),
                        Offset(cx + (cos(mAng) * w * 0.30f).toFloat(), cy + (sin(mAng) * w * 0.30f).toFloat()),
                        w * 0.030f, StrokeCap.Round
                    )
                    drawLine(
                        Color(0xFFFF9500),
                        Offset(cx - (cos(sAng) * w * 0.07f).toFloat(), cy - (sin(sAng) * w * 0.07f).toFloat()),
                        Offset(cx + (cos(sAng) * w * 0.33f).toFloat(), cy + (sin(sAng) * w * 0.33f).toFloat()),
                        w * 0.016f, StrokeCap.Round
                    )
                    drawCircle(Color(0xFFFF9500), w * 0.030f, Offset(cx, cy))
                    drawCircle(Color.White, w * 0.012f, Offset(cx, cy))
                }

                SystemIosIconType.CALCULATOR -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A2B30), Color(0xFF121316))))
                    // Glass top screen display
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color(0xFF3E4047), Color(0xFF282A30))),
                        Offset(w * 0.14f, h * 0.13f),
                        Size(w * 0.72f, h * 0.20f),
                        CornerRadius(w * 0.055f, w * 0.055f)
                    )
                    // 2x2 iOS 27 bold math buttons (+, -, x, =)
                    val r = w * 0.145f
                    val lx = w * 0.32f; val rx = w * 0.68f
                    val ty = h * 0.51f; val by = h * 0.79f
                    drawCircle(Color(0xFF4A4C54), r, Offset(lx, ty))
                    drawCircle(Color(0xFF4A4C54), r, Offset(rx, ty))
                    drawCircle(Color(0xFF4A4C54), r, Offset(lx, by))
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFB340), Color(0xFFFF9500))), r, Offset(rx, by))

                    val sw = w * 0.032f
                    val s = w * 0.068f
                    // Plus
                    drawLine(Color.White, Offset(lx - s, ty), Offset(lx + s, ty), sw, StrokeCap.Round)
                    drawLine(Color.White, Offset(lx, ty - s), Offset(lx, ty + s), sw, StrokeCap.Round)
                    // Minus
                    drawLine(Color.White, Offset(rx - s, ty), Offset(rx + s, ty), sw, StrokeCap.Round)
                    // Multiply
                    val ms = s * 0.78f
                    drawLine(Color.White, Offset(lx - ms, by - ms), Offset(lx + ms, by + ms), sw, StrokeCap.Round)
                    drawLine(Color.White, Offset(lx + ms, by - ms), Offset(lx - ms, by + ms), sw, StrokeCap.Round)
                    // Equals
                    drawLine(Color.White, Offset(rx - s, by - s * 0.42f), Offset(rx + s, by - s * 0.42f), sw, StrokeCap.Round)
                    drawLine(Color.White, Offset(rx - s, by + s * 0.42f), Offset(rx + s, by + s * 0.42f), sw, StrokeCap.Round)
                }

                SystemIosIconType.CONTACTS -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFAFBFD), Color(0xFFE5E7EE))))
                    val tabColors = listOf(Color(0xFFFF453A), Color(0xFFFF9F0A), Color(0xFF30D158), Color(0xFF0A84FF))
                    tabColors.forEachIndexed { idx, col ->
                        drawRoundRect(
                            col,
                            Offset(w * 0.84f, h * (0.10f + idx * 0.21f)),
                            Size(w * 0.16f, h * 0.18f),
                            CornerRadius(w * 0.03f, w * 0.03f)
                        )
                    }
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFA0A5B1), Color(0xFF767B86))), w * 0.145f, Offset(w * 0.43f, h * 0.37f))
                    drawArc(
                        brush = Brush.verticalGradient(listOf(Color(0xFF9EA3AF), Color(0xFF727782))),
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(w * 0.19f, h * 0.53f), size = Size(w * 0.48f, h * 0.36f)
                    )
                }

                SystemIosIconType.CALENDAR -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3F4F8))))
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFF4D42), Color(0xFFE62B22))), Offset.Zero, Size(w, h * 0.31f))
                }

                SystemIosIconType.FILES -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5FB))))
                    val tab = Path().apply {
                        moveTo(w * 0.14f, h * 0.33f)
                        lineTo(w * 0.14f, h * 0.23f)
                        lineTo(w * 0.41f, h * 0.23f)
                        lineTo(w * 0.49f, h * 0.31f)
                        lineTo(w * 0.86f, h * 0.31f)
                        lineTo(w * 0.86f, h * 0.39f)
                        lineTo(w * 0.14f, h * 0.39f)
                        close()
                    }
                    drawPath(tab, Color(0xFF1982F5))
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color(0xFF66D1FF), Color(0xFF007AFF), Color(0xFF005ED9))),
                        Offset(w * 0.14f, h * 0.32f),
                        Size(w * 0.72f, h * 0.46f),
                        CornerRadius(w * 0.09f, w * 0.09f)
                    )
                    // Specular pocket lip
                    drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.19f, h * 0.38f), Offset(w * 0.81f, h * 0.38f), w * 0.018f, StrokeCap.Round)
                }

                SystemIosIconType.BROWSER -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEEF2F8))))
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xFF4CD2FF), Color(0xFF0A84FF), Color(0xFF0055D4))),
                        w * 0.41f, Offset(cx, cy)
                    )
                    // 24 crisp Safari compass ticks
                    for (i in 0 until 24) {
                        val ang = Math.toRadians(i * 15.0)
                        val rOut = w * 0.38f
                        val rIn = if (i % 2 == 0) w * 0.32f else w * 0.345f
                        drawLine(
                            color = Color.White.copy(alpha = if (i % 2 == 0) 0.92f else 0.55f),
                            start = Offset(cx + (cos(ang) * rIn).toFloat(), cy + (sin(ang) * rIn).toFloat()),
                            end = Offset(cx + (cos(ang) * rOut).toFloat(), cy + (sin(ang) * rOut).toFloat()),
                            strokeWidth = w * 0.015f,
                            cap = StrokeCap.Round
                        )
                    }
                    val redNeedle = Path().apply {
                        moveTo(cx + w * 0.21f, cy - h * 0.21f)
                        lineTo(cx + w * 0.052f, cy + h * 0.052f)
                        lineTo(cx - w * 0.052f, cy - h * 0.052f)
                        close()
                    }
                    val whiteNeedle = Path().apply {
                        moveTo(cx - w * 0.21f, cy + h * 0.21f)
                        lineTo(cx + w * 0.052f, cy + h * 0.052f)
                        lineTo(cx - w * 0.052f, cy - h * 0.052f)
                        close()
                    }
                    drawPath(redNeedle, Color(0xFFFF3B30))
                    drawPath(whiteNeedle, Color.White)
                    drawCircle(Color(0xFFE5E7EB), w * 0.032f, Offset(cx, cy))
                }

                SystemIosIconType.MAIL -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF0F6EF0), Color(0xFF39A4FF), Color(0xFF6DD4FF))))
                    drawRoundRect(Color.Black.copy(alpha = 0.14f), Offset(w * 0.15f, h * 0.30f), Size(w * 0.70f, h * 0.45f), CornerRadius(w * 0.07f, w * 0.07f))
                    drawRoundRect(Color.White, Offset(w * 0.15f, h * 0.27f), Size(w * 0.70f, h * 0.45f), CornerRadius(w * 0.07f, w * 0.07f))
                    val flap = Path().apply {
                        moveTo(w * 0.17f, h * 0.29f)
                        lineTo(cx, h * 0.54f)
                        lineTo(w * 0.83f, h * 0.29f)
                    }
                    drawPath(flap, Color(0xFF288AF6), style = Stroke(width = w * 0.038f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                SystemIosIconType.MAPS -> {
                    drawRect(Color(0xFFF4F1E8))
                    drawRect(Color(0xFF65DA80), Offset(0f, h * 0.56f), Size(w * 0.48f, h * 0.44f))
                    drawRect(Color(0xFF5AC8FA), Offset(w * 0.62f, 0f), Size(w * 0.38f, h * 0.46f))
                    drawLine(Color.White, Offset(0f, h * 0.48f), Offset(w, h * 0.48f), w * 0.12f)
                    drawLine(Color(0xFFFFCC00), Offset(w * 0.48f, 0f), Offset(w * 0.48f, h), w * 0.10f)
                    drawCircle(Color.White, w * 0.20f, Offset(w * 0.48f, h * 0.48f))
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFF339DFF), Color(0xFF0066E8))), w * 0.165f, Offset(w * 0.48f, h * 0.48f))
                    val arrow = Path().apply {
                        moveTo(w * 0.48f, h * 0.38f)
                        lineTo(w * 0.555f, h * 0.555f)
                        lineTo(w * 0.48f, h * 0.515f)
                        lineTo(w * 0.405f, h * 0.555f)
                        close()
                    }
                    drawPath(arrow, Color.White)
                }

                SystemIosIconType.WEATHER -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF1464DF), Color(0xFF3FA5FF), Color(0xFF7FD5FF))))
                    // Glowing golden sun
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE64D), Color(0xFFFFB800), Color.Transparent), Offset(w * 0.36f, h * 0.37f), w * 0.28f), w * 0.28f, Offset(w * 0.36f, h * 0.37f))
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFEE58), Color(0xFFFFB300))), w * 0.175f, Offset(w * 0.36f, h * 0.37f))
                    // Frosted translucent layered cloud
                    drawCircle(Color.White.copy(alpha = 0.94f), w * 0.155f, Offset(w * 0.43f, h * 0.56f))
                    drawCircle(Color.White.copy(alpha = 0.96f), w * 0.195f, Offset(w * 0.59f, h * 0.53f))
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.98f), Color(0xFFE5F2FF))),
                        Offset(w * 0.26f, h * 0.52f),
                        Size(w * 0.52f, h * 0.22f),
                        CornerRadius(w * 0.11f, w * 0.11f)
                    )
                }

                SystemIosIconType.NOTES -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF5F5F7))))
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFDE33), Color(0xFFF5B800))), Offset.Zero, Size(w, h * 0.29f))
                    for (x in 1..7) {
                        drawCircle(Color(0xFFD0D2D8), w * 0.018f, Offset(w * (x * 0.125f), h * 0.33f))
                    }
                    for (i in 1..3) {
                        val y = h * (0.35f + i * 0.17f)
                        drawLine(Color(0xFFD6D8DF), Offset(w * 0.12f, y), Offset(w * 0.88f, y), w * 0.022f)
                    }
                }

                SystemIosIconType.RECORDER -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF222328), Color(0xFF0E0F12))))
                    drawLine(Color.White.copy(alpha = 0.22f), Offset(w * 0.10f, cy), Offset(w * 0.90f, cy), w * 0.014f)
                    val heights = listOf(0.14f, 0.32f, 0.56f, 0.28f, 0.64f, 0.42f, 0.22f, 0.46f, 0.18f)
                    val startX = w * 0.16f
                    val gap = w * 0.085f
                    heights.forEachIndexed { idx, hf ->
                        val barH = h * hf
                        drawLine(
                            color = Color(0xFFFF3B30),
                            start = Offset(startX + idx * gap, cy - barH * 0.5f),
                            end = Offset(startX + idx * gap, cy + barH * 0.5f),
                            strokeWidth = w * 0.032f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                SystemIosIconType.STORE -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF33B9FF), Color(0xFF0077F5), Color(0xFF0055D9))))
                    // Iconic Apple App Store 'A' bars
                    drawLine(Color.White, Offset(cx, h * 0.22f), Offset(w * 0.25f, h * 0.74f), w * 0.075f, StrokeCap.Round)
                    drawLine(Color.White, Offset(cx, h * 0.22f), Offset(w * 0.75f, h * 0.74f), w * 0.075f, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.20f, h * 0.59f), Offset(w * 0.80f, h * 0.59f), w * 0.075f, StrokeCap.Round)
                }

                SystemIosIconType.COMPASS -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF282A30), Color(0xFF101114))))
                    drawCircle(Color.White.copy(alpha = 0.85f), w * 0.39f, Offset(cx, cy), style = Stroke(width = w * 0.025f))
                    val n1 = Path().apply { moveTo(cx, h * 0.18f); lineTo(cx + w * 0.065f, cy); lineTo(cx - w * 0.065f, cy); close() }
                    val n2 = Path().apply { moveTo(cx, h * 0.82f); lineTo(cx + w * 0.065f, cy); lineTo(cx - w * 0.065f, cy); close() }
                    drawPath(n1, Color(0xFFFF3B30))
                    drawPath(n2, Color.White)
                    drawCircle(Color(0xFF202227), w * 0.03f, Offset(cx, cy))
                }
            }

            // iOS 27 bright specular gloss + live icon brightness lift
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.34f),
                    0.30f to Color.White.copy(alpha = 0.06f),
                    0.80f to Color.Transparent,
                    1.0f to Color.White.copy(alpha = 0.16f)
                )
            )
            if (iconBright > 1.01f) {
                drawRect(Color.White.copy(alpha = ((iconBright - 1f) * 0.26f).coerceIn(0f, 0.18f)))
            } else if (iconBright < 0.99f) {
                drawRect(Color.Black.copy(alpha = ((1f - iconBright) * 0.35f).coerceIn(0f, 0.25f)))
            }
        }

        if (type == SystemIosIconType.CALENDAR) {
            Text(
                text = dayName,
                color = Color.White,
                fontSize = (size.value * 0.145f).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer { translationY = size.value * 0.07f }
            )
            Text(
                text = dayNum,
                color = Color(0xFF18191D),
                fontSize = (size.value * 0.45f).sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { translationY = -size.value * 0.04f }
            )
        }
    }
}

private fun DrawScope.drawPhoneHandset(cx: Float, cy: Float, span: Float, color: Color) {
    val r = span * 0.5f
    val path = Path().apply {
        moveTo(cx - r * 0.72f, cy - r * 0.68f)
        cubicTo(cx - r * 0.92f, cy - r * 0.45f, cx - r * 0.85f, cy + r * 0.05f, cx - r * 0.42f, cy + r * 0.48f)
        cubicTo(cx + r * 0.02f, cy + r * 0.90f, cx + r * 0.52f, cy + r * 0.95f, cx + r * 0.75f, cy + r * 0.72f)
        lineTo(cx + r * 0.88f, cy + r * 0.52f)
        cubicTo(cx + r * 0.94f, cy + r * 0.42f, cx + r * 0.88f, cy + r * 0.32f, cx + r * 0.76f, cy + r * 0.26f)
        lineTo(cx + r * 0.52f, cy + r * 0.16f)
        cubicTo(cx + r * 0.42f, cy + r * 0.12f, cx + r * 0.34f, cy + r * 0.16f, cx + r * 0.26f, cy + r * 0.24f)
        lineTo(cx + r * 0.18f, cy + r * 0.30f)
        cubicTo(cx - r * 0.02f, cy + r * 0.18f, cx - r * 0.18f, cy + r * 0.02f, cx - r * 0.30f, cy - r * 0.18f)
        lineTo(cx - r * 0.24f, cy - r * 0.26f)
        cubicTo(cx - r * 0.16f, cy - r * 0.34f, cx - r * 0.12f, cy - r * 0.42f, cx - r * 0.16f, cy - r * 0.52f)
        lineTo(cx - r * 0.26f, cy - r * 0.76f)
        cubicTo(cx - r * 0.32f, cy - r * 0.88f, cx - r * 0.42f, cy - r * 0.94f, cx - r * 0.52f, cy - r * 0.88f)
        close()
    }
    drawPath(path, color)
}
