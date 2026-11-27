package com.vanraj.ios26

import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class LockCustomState(
    val clockScaleY: Float = 1.42f,
    val clockTopOffsetDp: Int = 36,
    val glassAlpha: Float = 0.22f,
    val blurRadius: Float = 24f,
    val borderAlpha: Float = 0.55f,
    val leftAction: String = "torch",
    val rightAction: String = "camera",
    val showWidgets: Boolean = true
)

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
    val tapMod = if (onClick != null || onLongClick != null) {
        Modifier.pointerInput(onClick, onLongClick) {
            detectTapGestures(
                onTap = { onClick?.invoke() },
                onLongPress = { onLongClick?.invoke() }
            )
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.clip(shape).then(tapMod)) {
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

        Box(modifier = Modifier.matchParentSize(), content = content)
    }
}
