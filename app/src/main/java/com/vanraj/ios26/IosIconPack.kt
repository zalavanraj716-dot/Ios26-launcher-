package com.vanraj.ios26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private enum class IosMappedIcon {
    PHONE, MESSAGES, CAMERA, PHOTOS, SAFARI, CLOCK, CALENDAR, SETTINGS,
    CALCULATOR, NOTES, FILES, MAIL, MUSIC, WEATHER, MAPS, STORE, CONTACTS, RECORDER, NONE
}

private fun detectIosIcon(app: HomeAppItem): IosMappedIcon {
    val s = "${app.name.lowercase()}${app.pkg.lowercase()}"
    return when {
        listOf("dialer", "incallui", "telecom").any { s.contains(it) } || app.name.equals("Phone", true) -> IosMappedIcon.PHONE
        listOf("messaging", "mms", "sms").any { s.contains(it) } || app.name.equals("Messages", true) -> IosMappedIcon.MESSAGES
        listOf("camera", "opencamera").any { s.contains(it) } && !s.contains("scanner") -> IosMappedIcon.CAMERA
        listOf("gallery", "photos", "album").any { s.contains(it) } -> IosMappedIcon.PHOTOS
        listOf("chrome", "sbrowser", "browser", "firefox", "opera", "brave").any { s.contains(it) } -> IosMappedIcon.SAFARI
        listOf("deskclock", "clockapp").any { s.contains(it) } || app.name.equals("Clock", true) -> IosMappedIcon.CLOCK
        listOf("calendar").any { s.contains(it) } -> IosMappedIcon.CALENDAR
        s.contains("com.android.settings") || app.name.equals("Settings", true) -> IosMappedIcon.SETTINGS
        listOf("calculator", "sec.android.app.popupcalculator").any { s.contains(it) } -> IosMappedIcon.CALCULATOR
        listOf("notes", "keep", "samsungnotes").any { s.contains(it) } -> IosMappedIcon.NOTES
        listOf("myfiles", "documentsui", "filemanager").any { s.contains(it) } || app.name.equals("Files", true) -> IosMappedIcon.FILES
        listOf("gmail", "email", "mail").any { s.contains(it) } && !s.contains("voicemail") -> IosMappedIcon.MAIL
        listOf("music", "spotify", "ytmusic").any { s.contains(it) } -> IosMappedIcon.MUSIC
        listOf("weather").any { s.contains(it) } -> IosMappedIcon.WEATHER
        listOf("maps", "gmm").any { s.contains(it) } -> IosMappedIcon.MAPS
        listOf("vending", "galaxyapps", "play store").any { s.contains(it) } -> IosMappedIcon.STORE
        listOf("contacts").any { s.contains(it) } -> IosMappedIcon.CONTACTS
        listOf("voicenote", "recorder").any { s.contains(it) } -> IosMappedIcon.RECORDER
        else -> IosMappedIcon.NONE
    }
}

@Composable
fun IosAppIconView(
    app: HomeAppItem,
    size: Dp,
    useIphoneIcons: Boolean,
    modifier: Modifier = Modifier
) {
    val corner = (size.value * 0.24f).dp
    val shape = RoundedCornerShape(corner)
    val mapped = remember(app.pkg, app.name, useIphoneIcons) {
        if (useIphoneIcons) detectIosIcon(app) else IosMappedIcon.NONE
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(0.6.dp, Color.White.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (mapped == IosMappedIcon.NONE) {
            Image(
                bitmap = app.icon,
                contentDescription = app.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            when (mapped) {
                IosMappedIcon.PHONE -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF67F37C), Color(0xFF28CD41)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.56f)) {
                        val p = Path().apply {
                            moveTo(size.width * 0.22f, size.height * 0.14f)
                            lineTo(size.width * 0.38f, size.height * 0.32f)
                            lineTo(size.width * 0.28f, size.height * 0.44f)
                            cubicTo(size.width * 0.36f, size.height * 0.58f, size.width * 0.44f, size.height * 0.66f, size.width * 0.58f, size.height * 0.72f)
                            lineTo(size.width * 0.70f, size.height * 0.62f)
                            lineTo(size.width * 0.88f, size.height * 0.78f)
                            cubicTo(size.width * 0.78f, size.height * 0.94f, size.width * 0.46f, size.height * 0.92f, size.width * 0.24f, size.height * 0.70f)
                            cubicTo(size.width * 0.04f, size.height * 0.48f, size.width * 0.06f, size.height * 0.22f, size.width * 0.22f, size.height * 0.14f)
                            close()
                        }
                        drawPath(p, Color.White)
                    }
                }

                IosMappedIcon.MESSAGES -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF68F47D), Color(0xFF25C93E)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.64f)) {
                        drawOval(Color.White, Offset(0f, size.height * 0.08f), Size(size.width, size.height * 0.76f))
                        val tail = Path().apply {
                            moveTo(size.width * 0.22f, size.height * 0.70f)
                            lineTo(size.width * 0.08f, size.height * 0.94f)
                            lineTo(size.width * 0.42f, size.height * 0.80f)
                            close()
                        }
                        drawPath(tail, Color.White)
                    }
                }

                IosMappedIcon.CAMERA -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE5E6EA), Color(0xFFA9ADB6)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.72f)) {
                        drawRoundRect(Color(0xFF22242A), Offset(0f, size.height * 0.22f), Size(size.width, size.height * 0.64f), CornerRadius(size.width * 0.14f))
                        drawRoundRect(Color(0xFF22242A), Offset(size.width * 0.28f, size.height * 0.10f), Size(size.width * 0.44f, size.height * 0.20f), CornerRadius(size.width * 0.08f))
                        drawCircle(Color(0xFF8C929D), size.minDimension * 0.22f, Offset(size.width * 0.50f, size.height * 0.54f))
                        drawCircle(Color(0xFF1A1C22), size.minDimension * 0.16f, Offset(size.width * 0.50f, size.height * 0.54f))
                        drawCircle(Color(0xFF3A82F6), size.minDimension * 0.07f, Offset(size.width * 0.54f, size.height * 0.50f))
                        drawCircle(Color(0xFFFFD60A), size.minDimension * 0.05f, Offset(size.width * 0.82f, size.height * 0.34f))
                    }
                }

                IosMappedIcon.PHOTOS -> Box(
                    Modifier.fillMaxSize().background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.76f)) {
                        val colors = listOf(Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF00C7BE), Color(0xFF0A84FF), Color(0xFF5856D6), Color(0xFFAF52DE), Color(0xFFFF2D55))
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.26f
                        for (i in 0 until 8) {
                            val a = Math.toRadians((i * 45 - 90).toDouble())
                            val px = c.x + (cos(a) * size.minDimension * 0.22f).toFloat()
                            val py = c.y + (sin(a) * size.minDimension * 0.22f).toFloat()
                            drawCircle(colors[i].copy(alpha = 0.82f), r * 0.68f, Offset(px, py))
                        }
                    }
                }

                IosMappedIcon.SAFARI -> Box(
                    Modifier.fillMaxSize().background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.84f)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f
                        drawCircle(Brush.verticalGradient(listOf(Color(0xFF35C7FF), Color(0xFF0066FF))), r, c)
                        val redNeedle = Path().apply {
                            moveTo(c.x + r * 0.55f, c.y - r * 0.55f)
                            lineTo(c.x - r * 0.14f, c.y - r * 0.14f)
                            lineTo(c.x + r * 0.14f, c.y + r * 0.14f)
                            close()
                        }
                        val whiteNeedle = Path().apply {
                            moveTo(c.x - r * 0.55f, c.y + r * 0.55f)
                            lineTo(c.x - r * 0.14f, c.y - r * 0.14f)
                            lineTo(c.x + r * 0.14f, c.y + r * 0.14f)
                            close()
                        }
                        drawPath(redNeedle, Color(0xFFFF3B30))
                        drawPath(whiteNeedle, Color.White)
                    }
                }

                IosMappedIcon.CLOCK -> {
                    val cal = remember { Calendar.getInstance() }
                    Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1E)), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize(0.84f)) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension / 2f
                            drawCircle(Color.White, r, c)
                            val hr = cal.get(Calendar.HOUR); val min = cal.get(Calendar.MINUTE)
                            val ha = Math.toRadians(((hr + min / 60.0) * 30.0 - 90.0))
                            val ma = Math.toRadians((min * 6.0 - 90.0))
                            drawLine(Color.Black, c, Offset(c.x + (cos(ha) * r * 0.50f).toFloat(), c.y + (sin(ha) * r * 0.50f).toFloat()), 2.6.dp.toPx(), StrokeCap.Round)
                            drawLine(Color.Black, c, Offset(c.x + (cos(ma) * r * 0.72f).toFloat(), c.y + (sin(ma) * r * 0.72f).toFloat()), 2.0.dp.toPx(), StrokeCap.Round)
                            drawCircle(Color(0xFFFF9500), 2.2.dp.toPx(), c)
                        }
                    }
                }

                IosMappedIcon.CALENDAR -> {
                    val dayName = remember { SimpleDateFormat("EEE", Locale.ENGLISH).format(Date()).uppercase() }
                    val dayNum = remember { SimpleDateFormat("d", Locale.ENGLISH).format(Date()) }
                    Column(
                        Modifier.fillMaxSize().background(Color.White).padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(dayName, color = Color(0xFFFF3B30), fontSize = (size.value * 0.17f).sp, fontWeight = FontWeight.Bold, lineHeight = (size.value * 0.19f).sp)
                        Text(dayNum, color = Color(0xFF1C1C1E), fontSize = (size.value * 0.44f).sp, fontWeight = FontWeight.Light, lineHeight = (size.value * 0.46f).sp)
                    }
                }

                IosMappedIcon.SETTINGS -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFD9DCE2), Color(0xFF8C919B)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.76f)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.40f
                        drawCircle(Color(0xFF3A3C42), r, c, style = Stroke(width = size.minDimension * 0.16f))
                        for (i in 0 until 8) {
                            val a = Math.toRadians((i * 45).toDouble())
                            drawLine(Color(0xFF3A3C42), c, Offset(c.x + (cos(a) * r * 1.15f).toFloat(), c.y + (sin(a) * r * 1.15f).toFloat()), size.minDimension * 0.10f, StrokeCap.Round)
                        }
                        drawCircle(Color(0xFFD0D4DC), size.minDimension * 0.18f, c)
                        drawCircle(Color(0xFF2C2E33), size.minDimension * 0.08f, c)
                    }
                }

                IosMappedIcon.CALCULATOR -> Box(
                    Modifier.fillMaxSize().background(Color(0xFF1C1C1E)).padding((size.value * 0.12f).dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Box(Modifier.fillMaxWidth().height((size.value * 0.22f).dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF38383A)))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Box(Modifier.size((size.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((size.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((size.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFFFF9F0A)))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Box(Modifier.size((size.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((size.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((size.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFFFF9F0A)))
                        }
                    }
                }

                IosMappedIcon.NOTES -> Column(Modifier.fillMaxSize().background(Color.White)) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight(0.28f).background(Brush.verticalGradient(listOf(Color(0xFFFFD60A), Color(0xFFFFC107)))))
                    Spacer(Modifier.height(4.dp))
                    repeat(3) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 3.dp).height(1.dp).background(Color(0xFFD8D8DC)))
                    }
                }

                IosMappedIcon.FILES -> Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize(0.72f)) {
                        drawRoundRect(Color(0xFF5AC8FA), Offset(0f, size.height * 0.14f), Size(size.width * 0.48f, size.height * 0.30f), CornerRadius(size.width * 0.10f))
                        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF34AADC), Color(0xFF007AFF))), Offset(0f, size.height * 0.26f), Size(size.width, size.height * 0.62f), CornerRadius(size.width * 0.14f))
                    }
                }

                IosMappedIcon.MAIL -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2AA7FF), Color(0xFF0064FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.66f)) {
                        drawRoundRect(Color.White, Offset(0f, size.height * 0.18f), Size(size.width, size.height * 0.64f), CornerRadius(size.width * 0.10f))
                        drawLine(Color(0xFF007AFF), Offset(size.width * 0.06f, size.height * 0.22f), Offset(size.width * 0.50f, size.height * 0.56f), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFF007AFF), Offset(size.width * 0.94f, size.height * 0.22f), Offset(size.width * 0.50f, size.height * 0.56f), 2.dp.toPx(), StrokeCap.Round)
                    }
                }

                IosMappedIcon.MUSIC -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFC5C7D), Color(0xFFFA233B)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♫", color = Color.White, fontSize = (size.value * 0.52f).sp, fontWeight = FontWeight.Bold)
                }

                IosMappedIcon.WEATHER -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1D6FE2), Color(0xFF5FC3FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.72f)) {
                        drawCircle(Color(0xFFFFD60A), size.minDimension * 0.26f, Offset(size.width * 0.64f, size.height * 0.34f))
                        drawCircle(Color.White.copy(alpha = 0.95f), size.minDimension * 0.24f, Offset(size.width * 0.38f, size.height * 0.56f))
                        drawCircle(Color.White.copy(alpha = 0.95f), size.minDimension * 0.20f, Offset(size.width * 0.62f, size.height * 0.60f))
                        drawRoundRect(Color.White.copy(alpha = 0.95f), Offset(size.width * 0.18f, size.height * 0.56f), Size(size.width * 0.62f, size.height * 0.24f), CornerRadius(size.height * 0.12f))
                    }
                }

                IosMappedIcon.MAPS -> Box(Modifier.fillMaxSize().background(Color(0xFFF2F2F7))) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Color(0xFF9BE79F), Offset(0f, 0f), Size(size.width * 0.55f, size.height * 0.52f))
                        drawRect(Color(0xFFFFD97D), Offset(size.width * 0.55f, 0f), Size(size.width * 0.45f, size.height * 0.52f))
                        drawLine(Color(0xFF0A84FF), Offset(size.width * 0.52f, 0f), Offset(size.width * 0.52f, size.height), size.width * 0.16f)
                        drawLine(Color.White, Offset(0f, size.height * 0.55f), Offset(size.width, size.height * 0.55f), size.height * 0.14f)
                        drawCircle(Color(0xFF0A84FF), size.minDimension * 0.17f, Offset(size.width * 0.52f, size.height * 0.55f))
                        drawCircle(Color.White, size.minDimension * 0.08f, Offset(size.width * 0.52f, size.height * 0.55f))
                    }
                }

                IosMappedIcon.STORE -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1BC2FF), Color(0xFF0066FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.64f)) {
                        val sw = 3.2.dp.toPx()
                        drawLine(Color.White, Offset(size.width * 0.50f, size.height * 0.14f), Offset(size.width * 0.20f, size.height * 0.84f), sw, StrokeCap.Round)
                        drawLine(Color.White, Offset(size.width * 0.50f, size.height * 0.14f), Offset(size.width * 0.80f, size.height * 0.84f), sw, StrokeCap.Round)
                        drawLine(Color.White, Offset(size.width * 0.14f, size.height * 0.66f), Offset(size.width * 0.86f, size.height * 0.66f), sw, StrokeCap.Round)
                    }
                }

                IosMappedIcon.CONTACTS -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE5E5EA), Color(0xFFC7C7CC)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.64f)) {
                        drawCircle(Color(0xFF8E8E93), size.minDimension * 0.22f, Offset(size.width * 0.50f, size.height * 0.34f))
                        drawArc(Color(0xFF8E8E93), 180f, 180f, true, Offset(size.width * 0.12f, size.height * 0.56f), Size(size.width * 0.76f, size.height * 0.60f))
                    }
                }

                IosMappedIcon.RECORDER -> Box(Modifier.fillMaxSize().background(Color(0xFF141416)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize(0.76f)) {
                        val bars = listOf(0.22f, 0.50f, 0.86f, 0.62f, 0.96f, 0.44f, 0.72f, 0.30f)
                        val step = size.width / bars.size
                        bars.forEachIndexed { i, h ->
                            val x = step * i + step / 2f
                            val top = size.height * (0.5f - h * 0.42f)
                            val bot = size.height * (0.5f + h * 0.42f)
                            drawLine(Color(0xFFFF3B30), Offset(x, top), Offset(x, bot), 2.4.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }

                IosMappedIcon.NONE -> {}
            }
        }
    }
}
