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

    // Never override third-party apps with system icons
    val thirdPartyBlock = listOf(
        "whatsapp", "instagram", "facebook", "telegram", "snapchat", "twitter",
        "discord", "youtube", "spotify", "netflix", "freefire", "pubg", "bgmi",
        "termux", "chatgpt", "openai", "claude", "gemini", "pinterest", "amazon",
        "flipkart", "paytm", "phonepe", "gpay", "truecaller", "mxplayer", "vlc"
    )
    if (thirdPartyBlock.any { p.contains(it) }) return null

    val isSystemPkg = !app.canUninstall ||
        p.startsWith("com.android.") ||
        p.startsWith("com.sec.android.") ||
        p.startsWith("com.samsung.android.") ||
        p.startsWith("com.google.android.") ||
        p.startsWith("com.miui.") ||
        p.startsWith("com.coloros.") ||
        p.startsWith("com.oplus.") ||
        p.startsWith("com.vivo.")

    return when {
        p.contains("dialer") || p.contains("incallui") || p == "com.android.phone" ||
            (isSystemPkg && (l == "phone" || l == "call" || l == "contacts & dialer")) -> SystemIosIconType.PHONE

        p.contains("messaging") || p == "com.android.mms" ||
            (isSystemPkg && (l == "messages" || l == "messaging" || l == "sms")) -> SystemIosIconType.MESSAGES

        (p.contains("camera") && !p.contains("scanner")) ||
            (isSystemPkg && l == "camera") -> SystemIosIconType.CAMERA

        p.contains("gallery") || p == "com.google.android.apps.photos" ||
            (isSystemPkg && (l == "gallery" || l == "photos" || l == "album")) -> SystemIosIconType.PHOTOS

        p == "com.android.settings" || p.contains(".settings") ||
            (isSystemPkg && l == "settings") -> SystemIosIconType.SETTINGS

        p.contains("deskclock") || p.contains("clockpackage") ||
            (isSystemPkg && (l == "clock" || l == "alarm")) -> SystemIosIconType.CLOCK

        p.contains("calculator") || p.contains("popupcalculator") ||
            (isSystemPkg && l == "calculator") -> SystemIosIconType.CALCULATOR

        p.contains(".contacts") || p == "com.android.contacts" ||
            (isSystemPkg && l == "contacts") -> SystemIosIconType.CONTACTS

        p.contains(".calendar") || p == "com.android.calendar" ||
            (isSystemPkg && l == "calendar") -> SystemIosIconType.CALENDAR

        p.contains("myfiles") || p.contains("documentsui") || p == "com.google.android.apps.nbu.files" ||
            (isSystemPkg && (l == "my files" || l == "files" || l == "file manager")) -> SystemIosIconType.FILES

        p.contains("sbrowser") || p == "com.android.browser" || p == "com.android.chrome" ||
            (isSystemPkg && (l == "internet" || l == "browser" || l == "chrome" || l == "safari")) -> SystemIosIconType.BROWSER

        p == "com.google.android.gm" || p.contains(".email") ||
            (isSystemPkg && (l == "gmail" || l == "email" || l == "mail")) -> SystemIosIconType.MAIL

        p == "com.google.android.apps.maps" ||
            (isSystemPkg && l == "maps") -> SystemIosIconType.MAPS

        p.contains("weather") || (isSystemPkg && l == "weather") -> SystemIosIconType.WEATHER

        p.contains("notes") || p == "com.google.android.keep" ||
            (isSystemPkg && (l == "notes" || l == "samsung notes" || l == "keep notes")) -> SystemIosIconType.NOTES

        p.contains("voicerecorder") || p.contains("soundrecorder") ||
            (isSystemPkg && (l == "voice recorder" || l == "recorder")) -> SystemIosIconType.RECORDER

        p == "com.android.vending" || p.contains("samsungapps") ||
            (isSystemPkg && (l == "play store" || l == "galaxy store")) -> SystemIosIconType.STORE

        p.contains("compass") || (isSystemPkg && l == "compass") -> SystemIosIconType.COMPASS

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
            (w / 2) to 2,
            (w / 2) to (h - 3),
            2 to (h / 2),
            (w - 3) to (h / 2),
            (w / 4) to 3,
            (w * 3 / 4) to 3
        )
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var cnt = 0L
        for ((x, y) in coords) {
            val c = px[y * w + x]
            val a = (c ushr 24) and 0xFF
            if (a > 210) {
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
        } else {
            Color(0xFFF4F5F8)
        }
    }.getOrDefault(Color(0xFFF4F5F8))
}

@Composable
fun IosAppIconView(
    app: HomeAppItem,
    size: Dp,
    useIphoneIcons: Boolean,
    modifier: Modifier = Modifier
) {
    val corner = (size.value * 0.225f).dp
    val shape = RoundedCornerShape(corner)
    val sysType = remember(app.pkg, app.name, app.canUninstall, useIphoneIcons) {
        if (useIphoneIcons) detectSystemIosIcon(app) else null
    }

    if (sysType != null) {
        SystemIphoneIconArt(type = sysType, size = size, shape = shape, modifier = modifier)
    } else {
        // Non-system apps keep their OWN logo inside a proper iPhone squircle with smart edge fill & glass sheen
        val bgFill = remember(app.pkg, app.icon) { sampleEdgeFillColor(app.icon) }
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(bgFill)
                .border(0.65.dp, Color.White.copy(alpha = 0.28f), shape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = app.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.06f
                        scaleY = 1.06f
                    }
            )
            // Subtle iOS 26 top specular glass sheen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.20f),
                            0.36f to Color.White.copy(alpha = 0.03f),
                            1.0f to Color.Black.copy(alpha = 0.06f)
                        )
                    )
            )
        }
    }
}

@Composable
private fun SystemIphoneIconArt(
    type: SystemIosIconType,
    size: Dp,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    val dayNum = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH).toString() }
    val dayName = remember {
        val days = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        days[(Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(0.75.dp, Color.White.copy(alpha = 0.34f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            when (type) {
                SystemIosIconType.PHONE -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF66F27A), Color(0xFF28CD41), Color(0xFF19A830))))
                    drawPhoneHandset(cx, cy, w * 0.54f, Color.White)
                }

                SystemIosIconType.MESSAGES -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF68F37C), Color(0xFF2AC845), Color(0xFF18A42E))))
                    drawOval(Color.White, Offset(w * 0.19f, h * 0.23f), Size(w * 0.62f, h * 0.47f))
                    val tail = Path().apply {
                        moveTo(w * 0.34f, h * 0.64f)
                        lineTo(w * 0.23f, h * 0.77f)
                        lineTo(w * 0.46f, h * 0.68f)
                        close()
                    }
                    drawPath(tail, Color.White)
                }

                SystemIosIconType.CAMERA -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFE7E9EE), Color(0xFFC5C9D2), Color(0xFFA7ACB7))))
                    // Camera body
                    drawRoundRect(
                        color = Color(0xFF23262D),
                        topLeft = Offset(w * 0.15f, h * 0.27f),
                        size = Size(w * 0.70f, h * 0.48f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    // Top prism bump
                    drawRoundRect(
                        color = Color(0xFF23262D),
                        topLeft = Offset(w * 0.34f, h * 0.20f),
                        size = Size(w * 0.32f, h * 0.12f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    // Yellow iOS indicator dot
                    drawCircle(Color(0xFFFFD60A), w * 0.032f, Offset(w * 0.24f, h * 0.36f))
                    // Multi-ring glass lens
                    drawCircle(Color(0xFF8E95A2), w * 0.18f, Offset(cx, h * 0.52f))
                    drawCircle(Color(0xFF11151F), w * 0.145f, Offset(cx, h * 0.52f))
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xFF2D6CDF), Color(0xFF0C1A38)), Offset(cx - w * 0.03f, h * 0.49f), w * 0.12f),
                        w * 0.095f,
                        Offset(cx, h * 0.52f)
                    )
                    drawCircle(Color.White.copy(alpha = 0.65f), w * 0.026f, Offset(cx - w * 0.035f, h * 0.485f))
                }

                SystemIosIconType.PHOTOS -> {
                    drawRect(Color.White)
                    val petalColors = listOf(
                        Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759),
                        Color(0xFF00C7BE), Color(0xFF007AFF), Color(0xFF5856D6), Color(0xFFAF52DE)
                    )
                    for (i in 0 until 8) {
                        rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
                            drawRoundRect(
                                color = petalColors[i].copy(alpha = 0.86f),
                                topLeft = Offset(cx - w * 0.085f, h * 0.13f),
                                size = Size(w * 0.17f, h * 0.31f),
                                cornerRadius = CornerRadius(w * 0.085f, w * 0.085f)
                            )
                        }
                    }
                    drawCircle(Color.White, w * 0.07f, Offset(cx, cy))
                }

                SystemIosIconType.SETTINGS -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFD6DAE2), Color(0xFF9EA4B0), Color(0xFF7B818E))))
                    drawCircle(Color(0xFF363A43), w * 0.38f, Offset(cx, cy))
                    drawCircle(Color.White, w * 0.34f, Offset(cx, cy), style = Stroke(width = w * 0.025f))
                    for (i in 0 until 12) {
                        val ang = Math.toRadians(i * 30.0)
                        val r1 = w * 0.18f
                        val r2 = w * 0.33f
                        drawLine(
                            color = Color(0xFFC5CAD3),
                            start = Offset(cx + (cos(ang) * r1).toFloat(), cy + (sin(ang) * r1).toFloat()),
                            end = Offset(cx + (cos(ang) * r2).toFloat(), cy + (sin(ang) * r2).toFloat()),
                            strokeWidth = w * 0.045f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(Color(0xFF8C929E), w * 0.16f, Offset(cx, cy))
                    drawCircle(Color(0xFF2B2F37), w * 0.08f, Offset(cx, cy))
                }

                SystemIosIconType.CLOCK -> {
                    drawRect(Color(0xFF141519))
                    drawCircle(Color.White, w * 0.41f, Offset(cx, cy))
                    for (i in 0 until 12) {
                        val ang = Math.toRadians(i * 30.0 - 90.0)
                        val rOut = w * 0.36f
                        val rIn = w * 0.31f
                        drawLine(
                            color = Color(0xFF1C1C1E),
                            start = Offset(cx + (cos(ang) * rIn).toFloat(), cy + (sin(ang) * rIn).toFloat()),
                            end = Offset(cx + (cos(ang) * rOut).toFloat(), cy + (sin(ang) * rOut).toFloat()),
                            strokeWidth = w * 0.022f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Hour hand
                    drawLine(Color(0xFF1C1C1E), Offset(cx, cy), Offset(cx - w * 0.14f, cy - h * 0.10f), w * 0.036f, StrokeCap.Round)
                    // Minute hand
                    drawLine(Color(0xFF1C1C1E), Offset(cx, cy), Offset(cx + w * 0.19f, cy - h * 0.18f), w * 0.028f, StrokeCap.Round)
                    // Orange-red second hand
                    drawLine(Color(0xFFFF9500), Offset(cx, cy + h * 0.07f), Offset(cx + w * 0.06f, cy - h * 0.28f), w * 0.015f, StrokeCap.Round)
                    drawCircle(Color(0xFFFF9500), w * 0.026f, Offset(cx, cy))
                }

                SystemIosIconType.CALCULATOR -> {
                    drawRect(Color(0xFF1C1C1E))
                    // Display bar
                    drawRoundRect(
                        color = Color(0xFF2C2C2E),
                        topLeft = Offset(w * 0.16f, h * 0.14f),
                        size = Size(w * 0.68f, h * 0.17f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    val cols = 3
                    val rows = 3
                    val startX = w * 0.24f
                    val startY = h * 0.43f
                    val stepX = w * 0.26f
                    val stepY = h * 0.21f
                    val btnR = w * 0.085f
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val btnColor = when {
                                c == 2 -> Color(0xFFFF9F0A)
                                r == 0 -> Color(0xFF636366)
                                else -> Color(0xFF3A3A3C)
                            }
                            drawCircle(btnColor, btnR, Offset(startX + c * stepX, startY + r * stepY))
                        }
                    }
                }

                SystemIosIconType.CONTACTS -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFF6F6F8), Color(0xFFE3E4E8))))
                    // Right rainbow index tabs
                    val tabColors = listOf(Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFF34C759), Color(0xFF007AFF))
                    tabColors.forEachIndexed { idx, col ->
                        drawRect(col, Offset(w * 0.86f, h * (0.12f + idx * 0.20f)), Size(w * 0.14f, h * 0.18f))
                    }
                    drawCircle(Color(0xFF8E8E93), w * 0.13f, Offset(w * 0.45f, h * 0.38f))
                    drawArc(
                        color = Color(0xFF8E8E93),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.23f, h * 0.53f),
                        size = Size(w * 0.44f, h * 0.34f)
                    )
                }

                SystemIosIconType.CALENDAR -> {
                    drawRect(Color.White)
                    drawRect(Color(0xFFFF3B30), Offset.Zero, Size(w, h * 0.31f))
                }

                SystemIosIconType.FILES -> {
                    drawRect(Color.White)
                    val tab = Path().apply {
                        moveTo(w * 0.16f, h * 0.32f)
                        lineTo(w * 0.16f, h * 0.25f)
                        lineTo(w * 0.42f, h * 0.25f)
                        lineTo(w * 0.49f, h * 0.32f)
                        close()
                    }
                    drawPath(tab, Color(0xFF36A3F7))
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF5AC8FA), Color(0xFF007AFF))),
                        topLeft = Offset(w * 0.16f, h * 0.31f),
                        size = Size(w * 0.68f, h * 0.46f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                    )
                }

                SystemIosIconType.BROWSER -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF5AC8FA), Color(0xFF007AFF))))
                    drawCircle(Color.White, w * 0.39f, Offset(cx, cy))
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF32ADE6), Color(0xFF0066DD))), w * 0.34f, Offset(cx, cy))
                    val redNeedle = Path().apply {
                        moveTo(cx + w * 0.18f, cy - h * 0.18f)
                        lineTo(cx + w * 0.045f, cy + h * 0.045f)
                        lineTo(cx - w * 0.045f, cy - h * 0.045f)
                        close()
                    }
                    val whiteNeedle = Path().apply {
                        moveTo(cx - w * 0.18f, cy + h * 0.18f)
                        lineTo(cx + w * 0.045f, cy + h * 0.045f)
                        lineTo(cx - w * 0.045f, cy - h * 0.045f)
                        close()
                    }
                    drawPath(redNeedle, Color(0xFFFF3B30))
                    drawPath(whiteNeedle, Color.White)
                    drawCircle(Color(0xFFD1D1D6), w * 0.03f, Offset(cx, cy))
                }

                SystemIosIconType.MAIL -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF1D7EF2), Color(0xFF5AC8FA))))
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.16f, h * 0.28f),
                        size = Size(w * 0.68f, h * 0.44f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                    val flap = Path().apply {
                        moveTo(w * 0.18f, h * 0.30f)
                        lineTo(cx, h * 0.53f)
                        lineTo(w * 0.82f, h * 0.30f)
                    }
                    drawPath(flap, Color(0xFF2889F5), style = Stroke(width = w * 0.036f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                SystemIosIconType.MAPS -> {
                    drawRect(Color(0xFFF3EFE6))
                    drawRect(Color(0xFF66D47E), Offset(0f, h * 0.58f), Size(w * 0.48f, h * 0.42f))
                    drawRect(Color(0xFF64D2FF), Offset(w * 0.64f, 0f), Size(w * 0.36f, h * 0.46f))
                    // Roads
                    drawLine(Color.White, Offset(0f, h * 0.48f), Offset(w, h * 0.48f), w * 0.11f)
                    drawLine(Color(0xFFFFCC00), Offset(w * 0.48f, 0f), Offset(w * 0.48f, h), w * 0.10f)
                    // Blue iOS navigation circle
                    drawCircle(Color(0xFF007AFF), w * 0.17f, Offset(w * 0.48f, h * 0.48f))
                    val arrow = Path().apply {
                        moveTo(w * 0.48f, h * 0.38f)
                        lineTo(w * 0.55f, h * 0.55f)
                        lineTo(w * 0.48f, h * 0.51f)
                        lineTo(w * 0.41f, h * 0.55f)
                        close()
                    }
                    drawPath(arrow, Color.White)
                }

                SystemIosIconType.WEATHER -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF1F74E8), Color(0xFF67C6FF))))
                    drawCircle(Color(0xFFFFD60A), w * 0.18f, Offset(w * 0.37f, h * 0.37f))
                    drawCircle(Color.White, w * 0.15f, Offset(w * 0.44f, h * 0.56f))
                    drawCircle(Color.White, w * 0.18f, Offset(w * 0.58f, h * 0.53f))
                    drawRoundRect(Color.White, Offset(w * 0.28f, h * 0.52f), Size(w * 0.48f, h * 0.21f), CornerRadius(w * 0.10f, w * 0.10f))
                }

                SystemIosIconType.NOTES -> {
                    drawRect(Color.White)
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFD60A), Color(0xFFF5B800))), Offset.Zero, Size(w, h * 0.28f))
                    for (i in 1..3) {
                        val y = h * (0.28f + i * 0.18f)
                        drawLine(Color(0xFFD1D1D6), Offset(w * 0.14f, y), Offset(w * 0.86f, y), w * 0.022f)
                    }
                }

                SystemIosIconType.RECORDER -> {
                    drawRect(Color(0xFF141416))
                    val heights = listOf(0.16f, 0.34f, 0.52f, 0.26f, 0.58f, 0.40f, 0.20f)
                    val startX = w * 0.20f
                    val gap = w * 0.10f
                    heights.forEachIndexed { idx, hf ->
                        val barH = h * hf
                        drawLine(
                            color = Color(0xFFFF3B30),
                            start = Offset(startX + idx * gap, cy - barH * 0.5f),
                            end = Offset(startX + idx * gap, cy + barH * 0.5f),
                            strokeWidth = w * 0.036f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                SystemIosIconType.STORE -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF33B5FF), Color(0xFF0066EE))))
                    drawLine(Color.White, Offset(cx, h * 0.24f), Offset(w * 0.28f, h * 0.72f), w * 0.07f, StrokeCap.Round)
                    drawLine(Color.White, Offset(cx, h * 0.24f), Offset(w * 0.72f, h * 0.72f), w * 0.07f, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.23f, h * 0.58f), Offset(w * 0.77f, h * 0.58f), w * 0.07f, StrokeCap.Round)
                }

                SystemIosIconType.COMPASS -> {
                    drawRect(Color(0xFF1C1C1E))
                    drawCircle(Color.White, w * 0.38f, Offset(cx, cy), style = Stroke(width = w * 0.025f))
                    val n1 = Path().apply { moveTo(cx, h * 0.20f); lineTo(cx + w * 0.06f, cy); lineTo(cx - w * 0.06f, cy); close() }
                    val n2 = Path().apply { moveTo(cx, h * 0.80f); lineTo(cx + w * 0.06f, cy); lineTo(cx - w * 0.06f, cy); close() }
                    drawPath(n1, Color(0xFFFF3B30))
                    drawPath(n2, Color.White)
                }
            }

            // iOS 26 top liquid-glass rim sheen on all system icons
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.26f),
                    0.35f to Color.White.copy(alpha = 0.04f),
                    1.0f to Color.Black.copy(alpha = 0.08f)
                )
            )
        }

        if (type == SystemIosIconType.CALENDAR) {
            Text(
                text = dayName,
                color = Color.White,
                fontSize = (size.value * 0.14f).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer { translationY = size.value * 0.07f }
            )
            Text(
                text = dayNum,
                color = Color(0xFF1C1C1E),
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { translationY = -size.value * 0.05f }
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
