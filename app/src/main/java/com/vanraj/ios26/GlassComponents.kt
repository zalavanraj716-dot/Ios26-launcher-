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

val LocalWaterdropIntensity = compositionLocalOf { 0.78f }
val LocalWidgetBlurDp = compositionLocalOf { 16f }

data class LockCustomState(
    val clockScaleY: Float = 1.42f,
    val clockTopOffsetDp: Int = 36,
    val glassAlpha: Float = 0.20f,
    val blurRadius: Float = 24f,
    val borderAlpha: Float = 0.50f,
    val leftAction: String = "torch",
    val rightAction: String = "camera",
    val showWidgets: Boolean = true,
    val wallpaperDimAlpha: Float = 0.12f,
    val backdropBlurDp: Float = 24f,
    val widgetBlurDp: Float = 16f,
    val lockBlurDp: Float = 0f,
    val waterdropIntensity: Float = 0.78f,
    val iconSizeDp: Float = 58f,
    val widgetTintArgb: Long = 0L
)

fun rubberBandOffset(drag: Float, limit: Float = 110f): Float {
    if (drag == 0f || limit <= 0f) return 0f
    return sign(drag) * limit * (1f - exp(-abs(drag) / limit))
}

fun Modifier.waterdropGlass(
    cornerRadius: Dp,
    fillAlpha: Float,
    borderAlpha: Float,
    waterdropIntensity: Float,
    tintColor: Color = Color.Transparent
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .drawWithCache {
        val w = waterdropIntensity.coerceIn(0f, 1f)
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)
        val baseGradient = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (fillAlpha + 0.14f * w).coerceAtMost(0.55f)),
                Color.White.copy(alpha = (fillAlpha * 0.35f).coerceAtLeast(0.03f)),
                Color.White.copy(alpha = (fillAlpha + 0.09f * w).coerceAtMost(0.42f))
            ),
            Offset.Zero, Offset(size.width, size.height)
        )
        val topSheen = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.54f * w), Color.White.copy(alpha = 0.16f * w), Color.Transparent),
            Offset(size.width * 0.26f, size.height * 0.14f),
            (size.minDimension * 0.76f).coerceAtLeast(1f)
        )
        val bottomCaustic = Brush.radialGradient(
            listOf(Color(0xFFD6F4FF).copy(alpha = 0.38f * w), Color.White.copy(alpha = 0.12f * w), Color.Transparent),
            Offset(size.width * 0.78f, size.height * 0.88f),
            (size.minDimension * 0.64f).coerceAtLeast(1f)
        )
        val depthShade = Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.15f * w)),
            startY = size.height * 0.52f, endY = size.height
        )
        val outerRim = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (borderAlpha + 0.38f * w).coerceAtMost(0.98f)),
                Color(0xFFDDF5FF).copy(alpha = (borderAlpha * 0.22f).coerceAtLeast(0.06f)),
                Color.White.copy(alpha = (borderAlpha * 0.85f + 0.14f * w).coerceAtMost(0.94f))
            ),
            Offset.Zero, Offset(size.width, size.height)
        )
        val innerBevel = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.58f * w), Color.Transparent, Color(0xFFC8F1FF).copy(alpha = 0.34f * w)),
            Offset.Zero, Offset(size.width * 0.88f, size.height)
        )
        val outerStrokePx = (1.1f + 0.8f * w).dp.toPx()
        val insetPx = outerStrokePx * 1.25f

        onDrawBehind {
            if (tintColor != Color.Transparent) drawRoundRect(color = tintColor, cornerRadius = cr)
            drawRoundRect(brush = baseGradient, cornerRadius = cr)
            if (w > 0.01f) {
                drawRoundRect(brush = depthShade, cornerRadius = cr)
                drawRoundRect(brush = topSheen, cornerRadius = cr)
                drawRoundRect(brush = bottomCaustic, cornerRadius = cr)
                if (size.width > insetPx * 2f && size.height > insetPx * 2f) {
                    val innerR = (radiusPx - insetPx).coerceAtLeast(0f)
                    drawRoundRect(
                        brush = innerBevel,
                        topLeft = Offset(insetPx, insetPx),
                        size = Size(size.width - insetPx * 2f, size.height - insetPx * 2f),
                        cornerRadius = CornerRadius(innerR, innerR),
                        style = Stroke(width = (1.15f * w).dp.toPx())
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
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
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
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.isMusicActive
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
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    glassAlpha: Float = 0.20f,
    blurRadius: Float = 24f,
    borderAlpha: Float = 0.50f,
    activeWhite: Boolean = false,
    tintColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val waterdrop = LocalWaterdropIntensity.current
    val widgetBlur = LocalWidgetBlurDp.current.coerceIn(0f, 36f)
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
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val px = widgetBlur * density
                                renderEffect = RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
                            }
                        }
                        .background(
                            if (tintColor != Color.Transparent) tintColor.copy(alpha = 0.32f)
                            else Color.White.copy(alpha = (widgetBlur / 160f).coerceIn(0.04f, 0.24f))
                        )
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .waterdropGlass(cornerRadius, glassAlpha, borderAlpha, waterdrop, tintColor)
            )
        }
        content()
    }
}
