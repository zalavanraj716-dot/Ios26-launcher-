package com.vanraj.ios26.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.roundToInt

@Composable
fun LiveWallpaperBackground(
    dimAlpha: Float = 0.12f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    // Activity window par FLAG_SHOW_WALLPAPER set kare chhe jethi live/static wallpaper pachhal dekhaay
    DisposableEffect(context) {
        val activity = context as? Activity
        activity?.window?.apply {
            addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            setBackgroundDrawableResource(android.R.color.transparent)
        }
        onDispose { }
    }

    // Fallback bitmap (jo window transparent na hoy to static wallpaper draw karshe)
    val wallpaperBitmap = remember(context) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            wm.drawable?.toBitmap()?.asImageBitmap()
        }.getOrNull()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.75f)))
        )
        content()
    }
}

object SystemBrightnessHelper {
    fun canWriteSettings(context: Context): Boolean {
        return Settings.System.canWrite(context)
    }

    fun openWriteSettingsPage(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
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

        // 1. Launcher window ni brightness tarat badle chhe
        (context as? Activity)?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = clamped
            win.attributes = lp
        }

        // 2. Jo WRITE_SETTINGS permission aapi hoy to system brightness pan badle chhe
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
