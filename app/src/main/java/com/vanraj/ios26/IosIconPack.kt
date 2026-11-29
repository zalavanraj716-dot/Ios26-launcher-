package com.vanraj.ios26

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

object ExtractedIosIconCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()
    private var glassIconLoaded = false
    private var glassIconBmp: ImageBitmap? = null

    fun loadGlassAppIcon(context: Context): ImageBitmap? {
        if (glassIconLoaded) return glassIconBmp
        glassIconBmp = runCatching {
            context.assets.open("glass_app_icon.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        glassIconLoaded = true
        return glassIconBmp
    }

    fun getOrRender(key: String, renderer: () -> Bitmap): ImageBitmap {
        return cache.getOrPut(key) { renderer().asImageBitmap() }
    }
}

private enum class IosMappedIcon {
    PHONE, MESSAGES, CAMERA, PHOTOS, SAFARI, CLOCK, CALENDAR, SETTINGS,
    CALCULATOR, NOTES, FILES, MAIL, MUSIC, WEATHER, MAPS, STORE,
    CONTACTS, RECORDER, WHATSAPP, INSTAGRAM, YOUTUBE, NONE
}

private fun detectIosIcon(app: HomeAppItem): IosMappedIcon {
    val s = "${app.name.lowercase()}${app.pkg.lowercase()}"
    return when {
        listOf("dialer", "incallui", "telecom").any { s.contains(it) } || app.name.equals("Phone", true) -> IosMappedIcon.PHONE
        listOf("messaging", "mms", "sms").any { s.contains(it) } || app.name.equals("Messages", true) -> IosMappedIcon.MESSAGES
        s.contains("whatsapp") -> IosMappedIcon.WHATSAPP
        s.contains("instagram") -> IosMappedIcon.INSTAGRAM
        s.contains("youtube") && !s.contains("music") -> IosMappedIcon.YOUTUBE
        listOf("camera", "opencamera").any { s.contains(it) } && !s.contains("scanner") -> IosMappedIcon.CAMERA
        listOf("gallery", "photos", "album").any { s.contains(it) } -> IosMappedIcon.PHOTOS
        listOf("chrome", "sbrowser", "browser", "firefox", "opera", "brave").any { s.contains(it) } -> IosMappedIcon.SAFARI
        listOf("deskclock", "clockapp").any { s.contains(it) } || app.name.equals("Clock", true) -> IosMappedIcon.CLOCK
        listOf("calendar").any { s.contains(it) } -> IosMappedIcon.CALENDAR
        s.contains("com.android.settings") || app.name.equals("Settings", true) -> IosMappedIcon.SETTINGS
        listOf("calculator", "popupcalculator").any { s.contains(it) } -> IosMappedIcon.CALCULATOR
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

private fun gradBg(c: Canvas, s: Float, top: Int, bot: Int) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, s, top, bot, Shader.TileMode.CLAMP)
    }
    c.drawRect(0f, 0f, s, s, p)
}

private fun renderIosBitmap(kind: IosMappedIcon): Bitmap {
    val sz = 192
    val s = sz.toFloat()
    val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    when (kind) {
        IosMappedIcon.PHONE -> {
            gradBg(c, s, 0xFF68F47D.toInt(), 0xFF22C53B.toInt())
            p.color = AColor.WHITE
            val path = Path().apply {
                moveTo(s * 0.30f, s * 0.22f)
                lineTo(s * 0.43f, s * 0.36f)
                lineTo(s * 0.35f, s * 0.46f)
                cubicTo(s * 0.41f, s * 0.56f, s * 0.46f, s * 0.61f, s * 0.56f, s * 0.66f)
                lineTo(s * 0.66f, s * 0.58f)
                lineTo(s * 0.80f, s * 0.71f)
                cubicTo(s * 0.72f, s * 0.84f, s * 0.46f, s * 0.82f, s * 0.30f, s * 0.66f)
                cubicTo(s * 0.16f, s * 0.50f, s * 0.18f, s * 0.28f, s * 0.30f, s * 0.22f)
                close()
            }
            c.drawPath(path, p)
        }

        IosMappedIcon.MESSAGES -> {
            gradBg(c, s, 0xFF6DF581.toInt(), 0xFF23C73D.toInt())
            p.color = AColor.WHITE
            c.drawOval(RectF(s * 0.16f, s * 0.20f, s * 0.84f, s * 0.74f), p)
            val tail = Path().apply {
                moveTo(s * 0.30f, s * 0.65f)
                lineTo(s * 0.20f, s * 0.82f)
                lineTo(s * 0.46f, s * 0.72f)
                close()
            }
            c.drawPath(tail, p)
        }

        IosMappedIcon.WHATSAPP -> {
            gradBg(c, s, 0xFF5DF075.toInt(), 0xFF1BB738.toInt())
            p.style = Paint.Style.STROKE
            p.strokeWidth = s * 0.075f
            p.color = AColor.WHITE
            c.drawCircle(s * 0.50f, s * 0.48f, s * 0.28f, p)
            p.style = Paint.Style.FILL
            val tail = Path().apply {
                moveTo(s * 0.28f, s * 0.64f)
                lineTo(s * 0.20f, s * 0.80f)
                lineTo(s * 0.38f, s * 0.74f)
                close()
            }
            c.drawPath(tail, p)
            val handset = Path().apply {
                moveTo(s * 0.38f, s * 0.34f)
                lineTo(s * 0.45f, s * 0.42f)
                lineTo(s * 0.41f, s * 0.47f)
                cubicTo(s * 0.45f, s * 0.53f, s * 0.48f, s * 0.56f, s * 0.54f, s * 0.59f)
                lineTo(s * 0.59f, s * 0.55f)
                lineTo(s * 0.66f, s * 0.61f)
                cubicTo(s * 0.62f, s * 0.68f, s * 0.47f, s * 0.67f, s * 0.38f, s * 0.57f)
                cubicTo(s * 0.30f, s * 0.48f, s * 0.31f, s * 0.38f, s * 0.38f, s * 0.34f)
                close()
            }
            c.drawPath(handset, p)
        }

        IosMappedIcon.INSTAGRAM -> {
            p.shader = LinearGradient(0f, s, s, 0f, intArrayOf(0xFFFFD521.toInt(), 0xFFFF543E.toInt(), 0xFFC837AB.toInt(), 0xFF515BD4.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, s, s, p)
            p.shader = null
            p.color = AColor.WHITE
            p.style = Paint.Style.STROKE
            p.strokeWidth = s * 0.065f
            c.drawRoundRect(RectF(s * 0.20f, s * 0.20f, s * 0.80f, s * 0.80f), s * 0.16f, s * 0.16f, p)
            c.drawCircle(s * 0.50f, s * 0.50f, s * 0.145f, p)
            p.style = Paint.Style.FILL
            c.drawCircle(s * 0.68f, s * 0.32f, s * 0.042f, p)
        }

        IosMappedIcon.YOUTUBE -> {
            c.drawColor(AColor.WHITE)
            p.color = 0xFFFF0000.toInt()
            c.drawRoundRect(RectF(s * 0.14f, s * 0.25f, s * 0.86f, s * 0.75f), s * 0.14f, s * 0.14f, p)
            p.color = AColor.WHITE
            val tri = Path().apply {
                moveTo(s * 0.43f, s * 0.38f)
                lineTo(s * 0.64f, s * 0.50f)
                lineTo(s * 0.43f, s * 0.62f)
                close()
            }
            c.drawPath(tri, p)
        }

        IosMappedIcon.CAMERA -> {
            gradBg(c, s, 0xFFECEEF2.toInt(), 0xFFAEB3BC.toInt())
            p.color = 0xFF1E2026.toInt()
            c.drawRoundRect(RectF(s * 0.14f, s * 0.29f, s * 0.86f, s * 0.77f), s * 0.10f, s * 0.10f, p)
            c.drawRoundRect(RectF(s * 0.34f, s * 0.21f, s * 0.66f, s * 0.34f), s * 0.06f, s * 0.06f, p)
            p.color = 0xFF9EA4AE.toInt()
            c.drawCircle(s * 0.50f, s * 0.53f, s * 0.17f, p)
            p.color = 0xFF14161B.toInt()
            c.drawCircle(s * 0.50f, s * 0.53f, s * 0.125f, p)
            p.color = 0xFF3B82F6.toInt()
            c.drawCircle(s * 0.53f, s * 0.50f, s * 0.052f, p)
            p.color = 0xFFFFD60A.toInt()
            c.drawCircle(s * 0.74f, s * 0.38f, s * 0.036f, p)
        }

        IosMappedIcon.PHOTOS -> {
            c.drawColor(AColor.WHITE)
            val colors = intArrayOf(0xFFFF9500.toInt(), 0xFFFFCC00.toInt(), 0xFF34C759.toInt(), 0xFF00C7BE.toInt(), 0xFF0A84FF.toInt(), 0xFF5856D6.toInt(), 0xFFAF52DE.toInt(), 0xFFFF2D55.toInt())
            for (i in 0 until 8) {
                c.save()
                c.rotate(i * 45f, s * 0.5f, s * 0.5f)
                p.color = (colors[i] and 0x00FFFFFF) or (0xCC shl 24)
                c.drawRoundRect(RectF(s * 0.42f, s * 0.13f, s * 0.58f, s * 0.45f), s * 0.08f, s * 0.08f, p)
                c.restore()
            }
        }

        IosMappedIcon.SAFARI -> {
            c.drawColor(AColor.WHITE)
            p.shader = LinearGradient(0f, s * 0.1f, 0f, s * 0.9f, 0xFF28C8FF.toInt(), 0xFF006AFF.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(s * 0.5f, s * 0.5f, s * 0.42f, p)
            p.shader = null
            val redN = Path().apply {
                moveTo(s * 0.74f, s * 0.26f)
                lineTo(s * 0.44f, s * 0.44f)
                lineTo(s * 0.56f, s * 0.56f)
                close()
            }
            val whiteN = Path().apply {
                moveTo(s * 0.26f, s * 0.74f)
                lineTo(s * 0.44f, s * 0.44f)
                lineTo(s * 0.56f, s * 0.56f)
                close()
            }
            p.color = 0xFFFF3B30.toInt(); c.drawPath(redN, p)
            p.color = AColor.WHITE; c.drawPath(whiteN, p)
        }

        IosMappedIcon.CLOCK -> {
            c.drawColor(0xFF1C1C1E.toInt())
            p.color = AColor.WHITE
            c.drawCircle(s * 0.5f, s * 0.5f, s * 0.42f, p)
            val cal = Calendar.getInstance()
            val hr = cal.get(Calendar.HOUR); val min = cal.get(Calendar.MINUTE)
            val ha = Math.toRadians((hr + min / 60.0) * 30.0 - 90.0)
            val ma = Math.toRadians(min * 6.0 - 90.0)
            p.color = 0xFF111111.toInt()
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = s * 0.042f
            c.drawLine(s * 0.5f, s * 0.5f, (s * 0.5 + cos(ha) * s * 0.21).toFloat(), (s * 0.5 + sin(ha) * s * 0.21).toFloat(), p)
            p.strokeWidth = s * 0.030f
            c.drawLine(s * 0.5f, s * 0.5f, (s * 0.5 + cos(ma) * s * 0.32).toFloat(), (s * 0.5 + sin(ma) * s * 0.32).toFloat(), p)
            p.color = 0xFFFF9500.toInt()
            c.drawCircle(s * 0.5f, s * 0.5f, s * 0.035f, p)
        }

        IosMappedIcon.CALENDAR -> {
            c.drawColor(AColor.WHITE)
            val dayName = SimpleDateFormat("EEE", Locale.ENGLISH).format(Date()).uppercase()
            val dayNum = SimpleDateFormat("d", Locale.ENGLISH).format(Date())
            p.textAlign = Paint.Align.CENTER
            p.color = 0xFFFF3B30.toInt()
            p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            p.textSize = s * 0.20f
            c.drawText(dayName, s * 0.5f, s * 0.34f, p)
            p.color = 0xFF1C1C1E.toInt()
            p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            p.textSize = s * 0.48f
            c.drawText(dayNum, s * 0.5f, s * 0.78f, p)
        }

        IosMappedIcon.SETTINGS -> {
            gradBg(c, s, 0xFFDFE2E8.toInt(), 0xFF8C919B.toInt())
            p.color = 0xFF34363C.toInt()
            p.style = Paint.Style.STROKE
            p.strokeWidth = s * 0.11f
            c.drawCircle(s * 0.5f, s * 0.5f, s * 0.27f, p)
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = s * 0.075f
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                c.drawLine((s * 0.5 + cos(a) * s * 0.24).toFloat(), (s * 0.5 + sin(a) * s * 0.24).toFloat(), (s * 0.5 + cos(a) * s * 0.38).toFloat(), (s * 0.5 + sin(a) * s * 0.38).toFloat(), p)
            }
            p.style = Paint.Style.FILL
            p.color = 0xFFD0D4DC.toInt(); c.drawCircle(s * 0.5f, s * 0.5f, s * 0.14f, p)
            p.color = 0xFF282A2F.toInt(); c.drawCircle(s * 0.5f, s * 0.5f, s * 0.065f, p)
        }

        IosMappedIcon.CALCULATOR -> {
            c.drawColor(0xFF1C1C1E.toInt())
            p.color = 0xFF38383A.toInt()
            c.drawRoundRect(RectF(s * 0.14f, s * 0.14f, s * 0.86f, s * 0.34f), s * 0.06f, s * 0.06f, p)
            val cols = floatArrayOf(0.26f, 0.50f, 0.74f)
            val rows = floatArrayOf(0.50f, 0.74f)
            for (r in rows) {
                for ((ci, cx) in cols.withIndex()) {
                    p.color = if (ci == 2) 0xFFFF9F0A.toInt() else 0xFF636366.toInt()
                    c.drawCircle(s * cx, s * r, s * 0.095f, p)
                }
            }
        }

        IosMappedIcon.NOTES -> {
            c.drawColor(AColor.WHITE)
            p.shader = LinearGradient(0f, 0f, 0f, s * 0.28f, 0xFFFFD60A.toInt(), 0xFFFFB800.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, s, s * 0.28f, p)
            p.shader = null
            p.color = 0xFFD4D4D8.toInt()
            p.strokeWidth = s * 0.018f
            for (y in listOf(0.46f, 0.62f, 0.78f)) c.drawLine(s * 0.12f, s * y, s * 0.88f, s * y, p)
        }

        IosMappedIcon.FILES -> {
            c.drawColor(AColor.WHITE)
            p.color = 0xFF5AC8FA.toInt()
            c.drawRoundRect(RectF(s * 0.16f, s * 0.22f, s * 0.50f, s * 0.42f), s * 0.07f, s * 0.07f, p)
            p.shader = LinearGradient(0f, s * 0.30f, 0f, s * 0.78f, 0xFF30B0FF.toInt(), 0xFF007AFF.toInt(), Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(s * 0.16f, s * 0.31f, s * 0.84f, s * 0.77f), s * 0.09f, s * 0.09f, p)
        }

        IosMappedIcon.MAIL -> {
            gradBg(c, s, 0xFF28AAFF.toInt(), 0xFF0064FF.toInt())
            p.color = AColor.WHITE
            c.drawRoundRect(RectF(s * 0.16f, s * 0.27f, s * 0.84f, s * 0.73f), s * 0.07f, s * 0.07f, p)
            p.color = 0xFF007AFF.toInt()
            p.strokeWidth = s * 0.036f
            p.strokeCap = Paint.Cap.ROUND
            c.drawLine(s * 0.20f, s * 0.31f, s * 0.50f, s * 0.54f, p)
            c.drawLine(s * 0.80f, s * 0.31f, s * 0.50f, s * 0.54f, p)
        }

        IosMappedIcon.MUSIC -> {
            gradBg(c, s, 0xFFFC5C7D.toInt(), 0xFFFA233B.toInt())
            p.color = AColor.WHITE
            p.textAlign = Paint.Align.CENTER
            p.textSize = s * 0.56f
            p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c.drawText("♫", s * 0.50f, s * 0.69f, p)
        }

        IosMappedIcon.WEATHER -> {
            gradBg(c, s, 0xFF1D6FE2.toInt(), 0xFF63C5FF.toInt())
            p.color = 0xFFFFD60A.toInt()
            c.drawCircle(s * 0.61f, s * 0.39f, s * 0.17f, p)
            p.color = 0xF4FFFFFF.toInt()
            c.drawCircle(s * 0.40f, s * 0.56f, s * 0.15f, p)
            c.drawCircle(s * 0.59f, s * 0.59f, s * 0.13f, p)
            c.drawRoundRect(RectF(s * 0.25f, s * 0.54f, s * 0.74f, s * 0.72f), s * 0.09f, s * 0.09f, p)
        }

        IosMappedIcon.MAPS -> {
            c.drawColor(0xFFF2F2F7.toInt())
            p.color = 0xFF9BE79F.toInt(); c.drawRect(0f, 0f, s * 0.55f, s * 0.52f, p)
            p.color = 0xFFFFD97D.toInt(); c.drawRect(s * 0.55f, 0f, s, s * 0.52f, p)
            p.color = 0xFF0A84FF.toInt(); p.strokeWidth = s * 0.15f; c.drawLine(s * 0.52f, 0f, s * 0.52f, s, p)
            p.color = AColor.WHITE; p.strokeWidth = s * 0.13f; c.drawLine(0f, s * 0.55f, s, s * 0.55f, p)
            p.color = 0xFF0A84FF.toInt(); c.drawCircle(s * 0.52f, s * 0.55f, s * 0.15f, p)
            p.color = AColor.WHITE; c.drawCircle(s * 0.52f, s * 0.55f, s * 0.07f, p)
        }

        IosMappedIcon.STORE -> {
            gradBg(c, s, 0xFF1BC2FF.toInt(), 0xFF0066FF.toInt())
            p.color = AColor.WHITE
            p.strokeWidth = s * 0.072f
            p.strokeCap = Paint.Cap.ROUND
            c.drawLine(s * 0.50f, s * 0.22f, s * 0.27f, s * 0.76f, p)
            c.drawLine(s * 0.50f, s * 0.22f, s * 0.73f, s * 0.76f, p)
            c.drawLine(s * 0.22f, s * 0.63f, s * 0.78f, s * 0.63f, p)
        }

        IosMappedIcon.CONTACTS -> {
            gradBg(c, s, 0xFFE8E8ED.toInt(), 0xFFC5C5CC.toInt())
            p.color = 0xFF7C7C82.toInt()
            c.drawCircle(s * 0.50f, s * 0.37f, s * 0.15f, p)
            c.drawArc(RectF(s * 0.20f, s * 0.56f, s * 0.80f, s * 0.96f), 180f, 180f, true, p)
        }

        IosMappedIcon.RECORDER -> {
            c.drawColor(0xFF141416.toInt())
            p.color = 0xFFFF3B30.toInt()
            p.strokeWidth = s * 0.042f
            p.strokeCap = Paint.Cap.ROUND
            val bars = floatArrayOf(0.18f, 0.42f, 0.72f, 0.50f, 0.80f, 0.38f, 0.60f, 0.24f)
            val step = (s * 0.76f) / bars.size
            bars.forEachIndexed { i, bh ->
                val x = s * 0.12f + step * i + step / 2f
                c.drawLine(x, s * (0.5f - bh * 0.4f), x, s * (0.5f + bh * 0.4f), p)
            }
        }

        IosMappedIcon.NONE -> {}
    }
    return bmp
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

    val iconBitmap = remember(mapped, app.pkg) {
        if (mapped == IosMappedIcon.NONE) {
            app.icon
        } else {
            val cacheKey = when (mapped) {
                IosMappedIcon.CLOCK -> {
                    val cal = Calendar.getInstance()
                    "clock_${cal.get(Calendar.HOUR)}_${cal.get(Calendar.MINUTE)}"
                }
                IosMappedIcon.CALENDAR -> "cal_${SimpleDateFormat("d", Locale.ENGLISH).format(Date())}"
                else -> mapped.name
            }
            ExtractedIosIconCache.getOrRender(cacheKey) { renderIosBitmap(mapped) }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(0.6.dp, Color.White.copy(alpha = 0.26f), shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = iconBitmap,
            contentDescription = app.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
