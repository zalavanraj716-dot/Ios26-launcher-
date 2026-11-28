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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class LockCustomState(
    val clockScaleY: Float = 1.42f,
    val clockTopOffsetDp: Int = 36,
    val glassAlpha: Float = 0.22f,
    val blurRadius: Float = 24f,
    val borderAlpha: Float = 0.55f,
    val leftAction: String = "torch",
    val rightAction: String = "camera",
    val showWidgets: Boolean = true,
    val wallpaperDimAlpha: Float = 0.14f,
    val backdropBlurDp: Float = 22f,
    val lockBlurDp: Float = 0f
)

@Composable
fun rememberIosClockFont(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            FontFamily(Typeface.createFromAsset(context.assets, "fonts/Number.otf"))
        }.getOrDefault(FontFamily.Default)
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
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun getCurrentBrightness(context: Context): Float {
        return runCatching {
            val value = Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                128
            )
            (value / 255f).coerceIn(0.05f, 1f)
        }.getOrDefault(0.5f)
    }

    fun setBrightness(context: Context, fraction: Float) {
        val clamped = fraction.coerceIn(0.02f, 1f)
        (context as? Activity)?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = clamped
            win.attributes = lp
        }
        if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    (clamped * 255f).roundToInt().coerceIn(5, 255)
                )
            }
        }
    }
}

object SystemVolumeHelper {
    fun getCurrentVolume(context: Context): Float {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setVolume(context: Context, fraction: Float) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    glassAlpha: Float = 0.22f,
    blurRadius: Float = 24f,
    borderAlpha: Float = 0.55f,
    activeWhite: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(modifier = modifier.clip(shape).then(clickMod)) {
        if (activeWhite) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.98f),
                                Color(0xFFEFF3F8).copy(alpha = 0.92f)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0f) {
                            renderEffect = RenderEffect.createBlurEffect(
                                blurRadius, blurRadius, Shader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        }
                    }
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = (glassAlpha + 0.10f).coerceAtMost(0.65f)),
                                Color.White.copy(alpha = (glassAlpha * 0.35f).coerceAtLeast(0.04f)),
                                Color.White.copy(alpha = (glassAlpha + 0.06f).coerceAtMost(0.55f))
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = (borderAlpha + 0.20f).coerceAtMost(0.95f)),
                            Color.White.copy(alpha = (borderAlpha * 0.35f).coerceAtLeast(0.10f)),
                            Color.White.copy(alpha = borderAlpha)
                        )
                    ),
                    shape = shape
                )
        )

        content()
    }
}


@Composable
fun rememberIosNumberCornerFont(): androidx.compose.ui.text.font.FontFamily {
    val context = androidx.compose.ui.platform.LocalContext.current
    return androidx.compose.runtime.remember(context) {
        runCatching {
            androidx.compose.ui.text.font.FontFamily(
                android.graphics.Typeface.createFromAsset(context.assets, "fonts/NumberCorner.otf")
            )
        }.getOrDefault(androidx.compose.ui.text.font.FontFamily.Default)
    }
}

@Composable
fun rememberIosTextFont(semiBold: Boolean = false): androidx.compose.ui.text.font.FontFamily {
    val context = androidx.compose.ui.platform.LocalContext.current
    val file = if (semiBold) "fonts/TextSemiBold.ttf" else "fonts/TextMedium.otf"
    return androidx.compose.runtime.remember(context, file) {
        runCatching {
            androidx.compose.ui.text.font.FontFamily(
                android.graphics.Typeface.createFromAsset(context.assets, file)
            )
        }.getOrDefault(androidx.compose.ui.text.font.FontFamily.Default)
    }
}
