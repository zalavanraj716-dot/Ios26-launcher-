package com.vanraj.ios26

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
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


object ExtractedIosIconCache {
    private val cache = HashMap<String, ImageBitmap?>()

    fun loadAssetIcon(context: Context, key: String): ImageBitmap? {
        if (cache.containsKey(key)) return cache[key]
        val bmp = runCatching {
            context.assets.open("ios_icons/$key.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        cache[key] = bmp
        return bmp
    }

    fun loadGlassAppIcon(context: Context): ImageBitmap? {
        val k = "__glass_app_icon__"
        if (cache.containsKey(k)) return cache[k]
        val bmp = runCatching {
            context.assets.open("glass_app_icon.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        cache[k] = bmp
        return bmp
    }

    fun assetKeyForApp(app: HomeAppItem): String? {
        val s = "${app.name.lowercase()} ${app.pkg.lowercase()}"
        return when {
            listOf("dialer", "incallui", "telecom").any { s.contains(it) } || app.name.equals("Phone", true) -> "phone"
            listOf("messaging", "mms", "sms").any { s.contains(it) } || app.name.equals("Messages", true) -> "messages"
            listOf("camera", "opencamera").any { s.contains(it) } && !s.contains("scanner") -> "camera"
            listOf("gallery", "photos", "album").any { s.contains(it) } -> "photos"
            listOf("chrome", "sbrowser", "browser", "firefox", "opera", "brave").any { s.contains(it) } -> "safari"
            listOf("deskclock", "clockapp").any { s.contains(it) } || app.name.equals("Clock", true) -> "clock"
            listOf("calendar").any { s.contains(it) } -> "calendar"
            s.contains("com.android.settings") || app.name.equals("Settings", true) -> "settings"
            listOf("calculator", "popupcalculator").any { s.contains(it) } -> "calculator"
            listOf("notes", "keep", "samsungnotes").any { s.contains(it) } -> "notes"
            listOf("myfiles", "documentsui", "filemanager").any { s.contains(it) } || app.name.equals("Files", true) -> "files"
            listOf("gmail", "email", "mail").any { s.contains(it) } && !s.contains("voicemail") -> "mail"
            listOf("music", "spotify", "ytmusic").any { s.contains(it) } -> "music"
            listOf("weather").any { s.contains(it) } -> "weather"
            listOf("maps", "gmm").any { s.contains(it) } -> "maps"
            listOf("vending", "galaxyapps", "play store").any { s.contains(it) } -> "store"
            listOf("contacts").any { s.contains(it) } -> "contacts"
            listOf("voicenote", "recorder").any { s.contains(it) } -> "recorder"
            s.contains("whatsapp") -> "whatsapp"
            s.contains("instagram") -> "instagram"
            s.contains("youtube") -> "youtube"
            else -> null
        }
    }
}

private enum class IosMappedIcon {
    PHONE, MESSAGES, CAMERA, PHOTOS, SAFARI, CLOCK, CALENDAR, SETTINGS,
    CALCULATOR, NOTES, FILES, MAIL, MUSIC, WEATHER, MAPS, STORE, CONTACTS, RECORDER, NONE
}

private fun detectIosIcon(app: HomeAppItem): IosMappedIcon {
    val s = "${app.name.lowercase()} ${app.pkg.lowercase()}"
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
    val context = LocalContext.current
    val iconDp = size
    val corner = (iconDp.value * 0.24f).dp
    val shape = RoundedCornerShape(corner)
    val extractedApkIcon = remember(app.pkg, app.name, useIphoneIcons) {
        if (!useIphoneIcons) null
        else ExtractedIosIconCache.assetKeyForApp(app)?.let { ExtractedIosIconCache.loadAssetIcon(context, it) }
    }
    val mapped = remember(app.pkg, app.name, useIphoneIcons) {
        if (useIphoneIcons) detectIosIcon(app) else IosMappedIcon.NONE
    }

    Box(
        modifier = modifier
            .size(iconDp)
            .clip(shape)
            .border(0.6.dp, Color.White.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (extractedApkIcon != null) {
            Image(
                bitmap = extractedApkIcon,
                contentDescription = app.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (mapped == IosMappedIcon.NONE) {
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
                        val w = this.size.width; val h = this.size.height
                        val p = Path().apply {
                            moveTo(w * 0.22f, h * 0.14f)
                            lineTo(w * 0.38f, h * 0.32f)
                            lineTo(w * 0.28f, h * 0.44f)
                            cubicTo(w * 0.36f, h * 0.58f, w * 0.44f, h * 0.66f, w * 0.58f, h * 0.72f)
                            lineTo(w * 0.70f, h * 0.62f)
                            lineTo(w * 0.88f, h * 0.78f)
                            cubicTo(w * 0.78f, h * 0.94f, w * 0.46f, h * 0.92f, w * 0.24f, h * 0.70f)
                            cubicTo(w * 0.04f, h * 0.48f, w * 0.06f, h * 0.22f, w * 0.22f, h * 0.14f)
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
                        val w = this.size.width; val h = this.size.height
                        drawOval(Color.White, Offset(0f, h * 0.08f), Size(w, h * 0.76f))
                        val tail = Path().apply {
                            moveTo(w * 0.22f, h * 0.70f)
                            lineTo(w * 0.08f, h * 0.94f)
                            lineTo(w * 0.42f, h * 0.80f)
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
                        val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                        drawRoundRect(Color(0xFF22242A), Offset(0f, h * 0.22f), Size(w, h * 0.64f), CornerRadius(w * 0.14f))
                        drawRoundRect(Color(0xFF22242A), Offset(w * 0.28f, h * 0.10f), Size(w * 0.44f, h * 0.20f), CornerRadius(w * 0.08f))
                        drawCircle(Color(0xFF8C929D), m * 0.22f, Offset(w * 0.50f, h * 0.54f))
                        drawCircle(Color(0xFF1A1C22), m * 0.16f, Offset(w * 0.50f, h * 0.54f))
                        drawCircle(Color(0xFF3A82F6), m * 0.07f, Offset(w * 0.54f, h * 0.50f))
                        drawCircle(Color(0xFFFFD60A), m * 0.05f, Offset(w * 0.82f, h * 0.34f))
                    }
                }

                IosMappedIcon.PHOTOS -> Box(
                    Modifier.fillMaxSize().background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.76f)) {
                        val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                        val colors = listOf(Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF00C7BE), Color(0xFF0A84FF), Color(0xFF5856D6), Color(0xFFAF52DE), Color(0xFFFF2D55))
                        val c = Offset(w / 2f, h / 2f)
                        val r = m * 0.26f
                        for (i in 0 until 8) {
                            val a = Math.toRadians((i * 45 - 90).toDouble())
                            val px = c.x + (cos(a) * m * 0.22f).toFloat()
                            val py = c.y + (sin(a) * m * 0.22f).toFloat()
                            drawCircle(colors[i].copy(alpha = 0.82f), r * 0.68f, Offset(px, py))
                        }
                    }
                }

                IosMappedIcon.SAFARI -> Box(
                    Modifier.fillMaxSize().background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.84f)) {
                        val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                        val c = Offset(w / 2f, h / 2f)
                        val r = m / 2f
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
                            val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                            val c = Offset(w / 2f, h / 2f)
                            val r = m / 2f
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
                        Text(dayName, color = Color(0xFFFF3B30), fontSize = (iconDp.value * 0.17f).sp, fontWeight = FontWeight.Bold, lineHeight = (iconDp.value * 0.19f).sp)
                        Text(dayNum, color = Color(0xFF1C1C1E), fontSize = (iconDp.value * 0.44f).sp, fontWeight = FontWeight.Light, lineHeight = (iconDp.value * 0.46f).sp)
                    }
                }

                IosMappedIcon.SETTINGS -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFD9DCE2), Color(0xFF8C919B)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.76f)) {
                        val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                        val c = Offset(w / 2f, h / 2f)
                        val r = m * 0.40f
                        drawCircle(Color(0xFF3A3C42), r, c, style = Stroke(width = m * 0.16f))
                        for (i in 0 until 8) {
                            val a = Math.toRadians((i * 45).toDouble())
                            drawLine(Color(0xFF3A3C42), c, Offset(c.x + (cos(a) * r * 1.15f).toFloat(), c.y + (sin(a) * r * 1.15f).toFloat()), m * 0.10f, StrokeCap.Round)
                        }
                        drawCircle(Color(0xFFD0D4DC), m * 0.18f, c)
                        drawCircle(Color(0xFF2C2E33), m * 0.08f, c)
                    }
                }

                IosMappedIcon.CALCULATOR -> Box(
                    Modifier.fillMaxSize().background(Color(0xFF1C1C1E)).padding((iconDp.value * 0.12f).dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Box(Modifier.fillMaxWidth().height((iconDp.value * 0.22f).dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF38383A)))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Box(Modifier.size((iconDp.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((iconDp.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((iconDp.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFFFF9F0A)))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Box(Modifier.size((iconDp.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((iconDp.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFF636366)))
                            Box(Modifier.size((iconDp.value * 0.22f).dp).clip(RoundedCornerShape(50)).background(Color(0xFFFF9F0A)))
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
                        val w = this.size.width; val h = this.size.height
                        drawRoundRect(Color(0xFF5AC8FA), Offset(0f, h * 0.14f), Size(w * 0.48f, h * 0.30f), CornerRadius(w * 0.10f))
                        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF34AADC), Color(0xFF007AFF))), Offset(0f, h * 0.26f), Size(w, h * 0.62f), CornerRadius(w * 0.14f))
                    }
                }

                IosMappedIcon.MAIL -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2AA7FF), Color(0xFF0064FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.66f)) {
                        val w = this.size.width; val h = this.size.height
                        drawRoundRect(Color.White, Offset(0f, h * 0.18f), Size(w, h * 0.64f), CornerRadius(w * 0.10f))
                        drawLine(Color(0xFF007AFF), Offset(w * 0.06f, h * 0.22f), Offset(w * 0.50f, h * 0.56f), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFF007AFF), Offset(w * 0.94f, h * 0.22f), Offset(w * 0.50f, h * 0.56f), 2.dp.toPx(), StrokeCap.Round)
                    }
                }

                IosMappedIcon.MUSIC -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFC5C7D), Color(0xFFFA233B)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♫", color = Color.White, fontSize = (iconDp.value * 0.52f).sp, fontWeight = FontWeight.Bold)
                }

                IosMappedIcon.WEATHER -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1D6FE2), Color(0xFF5FC3FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.72f)) {
                        val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                        drawCircle(Color(0xFFFFD60A), m * 0.26f, Offset(w * 0.64f, h * 0.34f))
                        drawCircle(Color.White.copy(alpha = 0.95f), m * 0.24f, Offset(w * 0.38f, h * 0.56f))
                        drawCircle(Color.White.copy(alpha = 0.95f), m * 0.20f, Offset(w * 0.62f, h * 0.60f))
                        drawRoundRect(Color.White.copy(alpha = 0.95f), Offset(w * 0.18f, h * 0.56f), Size(w * 0.62f, h * 0.24f), CornerRadius(h * 0.12f))
                    }
                }

                IosMappedIcon.MAPS -> Box(Modifier.fillMaxSize().background(Color(0xFFF2F2F7))) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                        drawRect(Color(0xFF9BE79F), Offset(0f, 0f), Size(w * 0.55f, h * 0.52f))
                        drawRect(Color(0xFFFFD97D), Offset(w * 0.55f, 0f), Size(w * 0.45f, h * 0.52f))
                        drawLine(Color(0xFF0A84FF), Offset(w * 0.52f, 0f), Offset(w * 0.52f, h), w * 0.16f)
                        drawLine(Color.White, Offset(0f, h * 0.55f), Offset(w, h * 0.55f), h * 0.14f)
                        drawCircle(Color(0xFF0A84FF), m * 0.17f, Offset(w * 0.52f, h * 0.55f))
                        drawCircle(Color.White, m * 0.08f, Offset(w * 0.52f, h * 0.55f))
                    }
                }

                IosMappedIcon.STORE -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1BC2FF), Color(0xFF0066FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.64f)) {
                        val w = this.size.width; val h = this.size.height
                        val sw = 3.2.dp.toPx()
                        drawLine(Color.White, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.20f, h * 0.84f), sw, StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.80f, h * 0.84f), sw, StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.14f, h * 0.66f), Offset(w * 0.86f, h * 0.66f), sw, StrokeCap.Round)
                    }
                }

                IosMappedIcon.CONTACTS -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE5E5EA), Color(0xFFC7C7CC)))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize(0.64f)) {
                        val w = this.size.width; val h = this.size.height; val m = this.size.minDimension
                        drawCircle(Color(0xFF8E8E93), m * 0.22f, Offset(w * 0.50f, h * 0.34f))
                        drawArc(Color(0xFF8E8E93), 180f, 180f, true, Offset(w * 0.12f, h * 0.56f), Size(w * 0.76f, h * 0.60f))
                    }
                }

                IosMappedIcon.RECORDER -> Box(Modifier.fillMaxSize().background(Color(0xFF141416)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize(0.76f)) {
                        val w = this.size.width; val h = this.size.height
                        val bars = listOf(0.22f, 0.50f, 0.86f, 0.62f, 0.96f, 0.44f, 0.72f, 0.30f)
                        val step = w / bars.size
                        bars.forEachIndexed { i, barH ->
                            val x = step * i + step / 2f
                            val top = h * (0.5f - barH * 0.42f)
                            val bot = h * (0.5f + barH * 0.42f)
                            drawLine(Color(0xFFFF3B30), Offset(x, top), Offset(x, bot), 2.4.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }

                IosMappedIcon.NONE -> {}
            }
        }
    }
}
