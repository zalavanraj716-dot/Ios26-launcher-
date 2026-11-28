package com.vanraj.ios26

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

val LocalWaterdropIntensity = compositionLocalOf { 0.88f }
val LocalWaterdropRefraction = compositionLocalOf { 0.85f }
val LocalWaterdropStrength = compositionLocalOf { 1.35f }
val LocalWidgetBlurDp = compositionLocalOf { 32f }

data class LockCustomState(
    val clockSizeSp: Float = 122f,
    val clockScaleX: Float = 1.0f,
    val clockScaleY: Float = 1.48f,
    val clockTopOffsetDp: Int = 28,
    val depthEffectEnabled: Boolean = true,
    val depthHeightFraction: Float = 0.42f,
    val depthEdgeSoftness: Float = 0.35f,
    val depthForegroundUri: String = "",
    val glassAlpha: Float = 0.22f,
    val blurRadius: Float = 28f,
    val borderAlpha: Float = 0.58f,
    val leftAction: String = "torch",
    val rightAction: String = "camera",
    val showWidgets: Boolean = true,
    val wallpaperDimAlpha: Float = 0.12f,
    val backdropBlurDp: Float = 28f,
    val widgetBlurDp: Float = 32f,
    val lockBlurDp: Float = 0f,
    val waterdropIntensity: Float = 0.88f,
    val waterdropRefraction: Float = 0.85f,
    val waterdropStrength: Float = 1.35f,
    val iconSizeDp: Float = 58f,
    val appLibraryIconSizeDp: Float = 50f,
    val showAppLabels: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val widgetTintArgb: Long = 0L
)

object LauncherPrefs {
    private const val PREF_NAME = "ios26_launcher_prefs"

    fun load(context: Context): LockCustomState {
        val p = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return LockCustomState(
            clockSizeSp = p.getFloat("clockSizeSp", 122f),
            clockScaleX = p.getFloat("clockScaleX", 1.0f),
            clockScaleY = p.getFloat("clockScaleY", 1.48f),
            clockTopOffsetDp = p.getInt("clockTopOffsetDp", 28),
            depthEffectEnabled = p.getBoolean("depthEffectEnabled", true),
            depthHeightFraction = p.getFloat("depthHeightFraction", 0.42f),
            depthEdgeSoftness = p.getFloat("depthEdgeSoftness", 0.35f),
            depthForegroundUri = p.getString("depthForegroundUri", "") ?: "",
            glassAlpha = p.getFloat("glassAlpha", 0.22f),
            blurRadius = p.getFloat("blurRadius", 28f),
            borderAlpha = p.getFloat("borderAlpha", 0.58f),
            leftAction = p.getString("leftAction", "torch") ?: "torch",
            rightAction = p.getString("rightAction", "camera") ?: "camera",
            showWidgets = p.getBoolean("showWidgets", true),
            wallpaperDimAlpha = p.getFloat("wallpaperDimAlpha", 0.12f),
            backdropBlurDp = p.getFloat("backdropBlurDp", 28f),
            widgetBlurDp = p.getFloat("widgetBlurDp", 32f),
            lockBlurDp = p.getFloat("lockBlurDp", 0f),
            waterdropIntensity = p.getFloat("waterdropIntensity", 0.88f),
            waterdropRefraction = p.getFloat("waterdropRefraction", 0.85f),
            waterdropStrength = p.getFloat("waterdropStrength", 1.35f),
            iconSizeDp = p.getFloat("iconSizeDp", 58f),
            appLibraryIconSizeDp = p.getFloat("appLibraryIconSizeDp", 50f),
            showAppLabels = p.getBoolean("showAppLabels", true),
            animationSpeed = p.getFloat("animationSpeed", 1.0f),
            widgetTintArgb = p.getLong("widgetTintArgb", 0L)
        )
    }

    fun save(context: Context, s: LockCustomState) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putFloat("clockSizeSp", s.clockSizeSp)
            .putFloat("clockScaleX", s.clockScaleX)
            .putFloat("clockScaleY", s.clockScaleY)
            .putInt("clockTopOffsetDp", s.clockTopOffsetDp)
            .putBoolean("depthEffectEnabled", s.depthEffectEnabled)
            .putFloat("depthHeightFraction", s.depthHeightFraction)
            .putFloat("depthEdgeSoftness", s.depthEdgeSoftness)
            .putString("depthForegroundUri", s.depthForegroundUri)
            .putFloat("glassAlpha", s.glassAlpha)
            .putFloat("blurRadius", s.blurRadius)
            .putFloat("borderAlpha", s.borderAlpha)
            .putString("leftAction", s.leftAction)
            .putString("rightAction", s.rightAction)
            .putBoolean("showWidgets", s.showWidgets)
            .putFloat("wallpaperDimAlpha", s.wallpaperDimAlpha)
            .putFloat("backdropBlurDp", s.backdropBlurDp)
            .putFloat("widgetBlurDp", s.widgetBlurDp)
            .putFloat("lockBlurDp", s.lockBlurDp)
            .putFloat("waterdropIntensity", s.waterdropIntensity)
            .putFloat("waterdropRefraction", s.waterdropRefraction)
            .putFloat("waterdropStrength", s.waterdropStrength)
            .putFloat("iconSizeDp", s.iconSizeDp)
            .putFloat("appLibraryIconSizeDp", s.appLibraryIconSizeDp)
            .putBoolean("showAppLabels", s.showAppLabels)
            .putFloat("animationSpeed", s.animationSpeed)
            .putLong("widgetTintArgb", s.widgetTintArgb)
            .apply()
    }
}

fun rubberBandOffset(drag: Float, limit: Float = 110f): Float {
    if (drag == 0f || limit <= 0f) return 0f
    return sign(drag) * limit * (1f - exp(-abs(drag) / limit))
}

@Composable
fun Modifier.waterdropGlass(
    cornerRadius: Dp,
    fillAlpha: Float,
    borderAlpha: Float,
    waterdropIntensity: Float,
    tintColor: Color = Color.Transparent,
    refraction: Float = LocalWaterdropRefraction.current,
    strength: Float = LocalWaterdropStrength.current
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .drawWithCache {
        val w = waterdropIntensity.coerceIn(0f, 1f)
        val rf = refraction.coerceIn(0f, 1f)
        val st = strength.coerceIn(0.4f, 2.2f)
        val power = (w * st).coerceIn(0f, 2.2f)
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)

        val baseGradient = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (fillAlpha + 0.14f * power).coerceIn(0f, 0.68f)),
                Color.White.copy(alpha = (fillAlpha * 0.36f).coerceIn(0.03f, 0.35f)),
                Color(0xFFFFF7EC).copy(alpha = (fillAlpha + 0.11f * power).coerceIn(0f, 0.56f))
            ),
            Offset.Zero, Offset(size.width, size.height)
        )
        val topMeniscus = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (0.42f * power * (0.45f + 0.55f * rf)).coerceIn(0f, 0.85f)),
                Color.White.copy(alpha = (0.14f * power).coerceIn(0f, 0.35f)),
                Color.Transparent
            ),
            startY = 0f, endY = size.height * 0.30f
        )
        val cornerDroplet = Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = (0.48f * power * rf).coerceIn(0f, 0.90f)),
                Color(0xFFFFE5BE).copy(alpha = (0.24f * power * rf).coerceIn(0f, 0.52f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.84f, size.height * 0.15f),
            radius = (size.minDimension * 0.50f).coerceAtLeast(1f)
        )
        val topLeftSheen = Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = (0.46f * power).coerceIn(0f, 0.88f)),
                Color(0xFFD9F6FF).copy(alpha = (0.18f * power).coerceIn(0f, 0.42f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.20f, size.height * 0.13f),
            radius = (size.minDimension * 0.72f).coerceAtLeast(1f)
        )
        val bottomCaustic = Brush.radialGradient(
            listOf(
                Color(0xFFCFF4FF).copy(alpha = (0.36f * power * rf).coerceIn(0f, 0.78f)),
                Color.White.copy(alpha = (0.16f * power).coerceIn(0f, 0.40f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.74f, size.height * 0.90f),
            radius = (size.minDimension * 0.68f).coerceAtLeast(1f)
        )
        val innerDepth = Brush.verticalGradient(
            listOf(
                Color.Black.copy(alpha = (0.09f * rf * st).coerceIn(0f, 0.22f)),
                Color.Transparent,
                Color.Black.copy(alpha = (0.17f * power).coerceIn(0f, 0.34f))
            ),
            startY = 0f, endY = size.height
        )
        val outerRim = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (borderAlpha + 0.34f * power).coerceIn(0f, 1f)),
                Color(0xFFCCF2FF).copy(alpha = (borderAlpha * 0.30f + 0.08f * st).coerceIn(0.06f, 0.55f)),
                Color.White.copy(alpha = (borderAlpha * 0.88f + 0.18f * power).coerceIn(0f, 0.98f))
            ),
            Offset.Zero, Offset(size.width, size.height)
        )
        val liquidLensRing = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (0.58f * power * rf).coerceIn(0f, 0.96f)),
                Color.Transparent,
                Color(0xFFFFF1D6).copy(alpha = (0.38f * power * rf).coerceIn(0f, 0.78f)),
                Color(0xFFBDF0FF).copy(alpha = (0.40f * power * rf).coerceIn(0f, 0.82f))
            ),
            Offset.Zero, Offset(size.width, size.height)
        )

        val outerStrokePx = (1.1f + 0.95f * power).coerceAtMost(3.4f).dp.toPx()
        val lensStrokePx = (2.2f * power * rf).coerceAtMost(5.5f).dp.toPx()
        val insetPx = outerStrokePx + lensStrokePx * 0.55f
        val specularStrokePx = (1.6f * power).coerceAtMost(3.8f).dp.toPx()

        onDrawBehind {
            if (tintColor != Color.Transparent) drawRoundRect(color = tintColor, cornerRadius = cr)
            drawRoundRect(brush = baseGradient, cornerRadius = cr)
            if (w > 0.01f) {
                drawRoundRect(brush = innerDepth, cornerRadius = cr)
                drawRoundRect(brush = topMeniscus, cornerRadius = cr)
                drawRoundRect(brush = topLeftSheen, cornerRadius = cr)
                if (rf > 0.05f) drawRoundRect(brush = cornerDroplet, cornerRadius = cr)
                drawRoundRect(brush = bottomCaustic, cornerRadius = cr)
                if (lensStrokePx > 0.5f && size.width > insetPx * 2f && size.height > insetPx * 2f) {
                    val innerR = (radiusPx - insetPx).coerceAtLeast(0f)
                    drawRoundRect(
                        brush = liquidLensRing,
                        topLeft = Offset(insetPx, insetPx),
                        size = Size(size.width - insetPx * 2f, size.height - insetPx * 2f),
                        cornerRadius = CornerRadius(innerR, innerR),
                        style = Stroke(width = lensStrokePx)
                    )
                }
                // Extra crisp top-edge specular waterdrop highlight when Strong mode is raised
                if (st > 0.85f && size.width > radiusPx * 2.4f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = (0.45f * power).coerceIn(0f, 0.92f)),
                                Color.Transparent
                            )
                        ),
                        start = Offset(radiusPx * 0.7f, outerStrokePx * 1.15f),
                        end = Offset(size.width - radiusPx * 0.7f, outerStrokePx * 1.15f),
                        strokeWidth = specularStrokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawRoundRect(brush = outerRim, cornerRadius = cr, style = Stroke(width = outerStrokePx))
        }
    }

@Composable
fun rememberIosClockFont(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        runCatching { FontFamily(Typeface.createFromAsset(context.assets, "fonts/Number.otf")) }
            .getOrDefault(FontFamily.Default)
    }
}

@Composable
fun rememberIosNumberCornerFont(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        runCatching { FontFamily(Typeface.createFromAsset(context.assets, "fonts/NumberCorner.otf")) }
            .getOrDefault(FontFamily.Default)
    }
}

@Composable
fun rememberIosTextFont(semiBold: Boolean = false): FontFamily {
    val context = LocalContext.current
    val file = if (semiBold) "fonts/TextSemiBold.ttf" else "fonts/TextMedium.otf"
    return remember(context, file) {
        runCatching { FontFamily(Typeface.createFromAsset(context.assets, file)) }
            .getOrDefault(FontFamily.Default)
    }
}

fun readBatteryLevel(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val lvl = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
    return if (lvl in 0..100) lvl else 88
}

fun toggleTorchSafe(context: Context, enable: Boolean): Boolean = runCatching {
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val id = cm.cameraIdList.firstOrNull {
        val c = cm.getCameraCharacteristics(it)
        c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK &&
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    } ?: return false
    cm.setTorchMode(id, enable)
    true
}.getOrDefault(false)

object SystemBrightnessHelper {
    fun canWriteSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun openWriteSettingsPage(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun getCurrentBrightness(context: Context): Float = runCatching {
        val value = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        (value / 255f).coerceIn(0.05f, 1f)
    }.getOrDefault(0.5f)

    fun setBrightness(context: Context, fraction: Float) {
        val clamped = fraction.coerceIn(0.02f, 1f)
        (context as? Activity)?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = clamped
            win.attributes = lp
        }
        if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (clamped * 255f).roundToInt().coerceIn(5, 255))
            }
        }
    }
}

object SystemVolumeHelper {
    fun getCurrentVolume(context: Context): Float {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setVolume(context: Context, fraction: Float) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max), 0)
    }
}

object SystemMediaHelper {
    fun isMusicActive(context: Context): Boolean = runCatching {
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).isMusicActive
    }.getOrDefault(false)

    fun sendMediaKey(context: Context, keyCode: Int) {
        runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    fun openMusicApp(context: Context) {
        runCatching {
            context.startActivity(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    glassAlpha: Float = 0.22f,
    blurRadius: Float = 28f,
    borderAlpha: Float = 0.58f,
    activeWhite: Boolean = false,
    tintColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val waterdrop = LocalWaterdropIntensity.current
    val refraction = LocalWaterdropRefraction.current
    val strength = LocalWaterdropStrength.current
    val widgetBlur = LocalWidgetBlurDp.current.coerceIn(0f, 80f)
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(modifier = modifier.clip(shape).then(clickMod)) {
        if (activeWhite) {
            Box(
                modifier = Modifier.matchParentSize().background(
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.96f), Color(0xFFEAF2FA).copy(alpha = 0.90f)))
                )
            )
        } else {
            if (widgetBlur > 0.5f) {
                val frostFactor = (widgetBlur / 80f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val px = (widgetBlur * density * 1.15f).coerceIn(1f, 180f)
                                renderEffect = RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
                            }
                        }
                        .background(
                            if (tintColor != Color.Transparent) tintColor.copy(alpha = (0.18f + 0.42f * frostFactor).coerceIn(0f, 0.65f))
                            else Color.White.copy(alpha = (0.08f + 0.34f * frostFactor).coerceIn(0f, 0.46f))
                        )
                )
                if (frostFactor > 0.35f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color(0xFFF6F8FC).copy(alpha = ((frostFactor - 0.35f) * 0.36f).coerceIn(0f, 0.28f)))
                    )
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .waterdropGlass(cornerRadius, glassAlpha, borderAlpha, waterdrop, tintColor, refraction, strength)
            )
        }
        content()
    }
}
