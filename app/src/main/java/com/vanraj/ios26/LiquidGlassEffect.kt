package com.vanraj.ios26

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

val LocalLiquidDistortion = compositionLocalOf { 34f }
val LocalLiquidNoiseFreq = compositionLocalOf { 0.008f }
val LocalLiquidInnerGlow = compositionLocalOf { 0.65f }

private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float freq;
uniform float strength;
uniform float innerGlow;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float vnoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

half4 main(float2 fragCoord) {
    float2 res = max(resolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;

    float2 nCoord = fragCoord * max(freq, 0.001);
    float nx = vnoise(nCoord) - 0.5;
    float ny = vnoise(nCoord + float2(31.7, 17.3)) - 0.5;

    float2 centered = uv - float2(0.5, 0.5);
    float edgeFactor = smoothstep(0.16, 0.50, max(abs(centered.x), abs(centered.y)));
    float2 lensDisp = centered * edgeFactor * (strength * 0.24);
    float2 noiseDisp = float2(nx, ny) * (strength * 0.42);

    float2 samplePos = clamp(fragCoord + noiseDisp + lensDisp, float2(0.5), res - float2(0.5));
    half4 col = content.eval(samplePos);

    if (strength > 12.0) {
        float2 shift = centered * edgeFactor * (strength * 0.04);
        half r = content.eval(clamp(samplePos + shift, float2(0.5), res - float2(0.5))).r;
        half b = content.eval(clamp(samplePos - shift, float2(0.5), res - float2(0.5))).b;
        col = half4(mix(col.r, r, half(0.45)), col.g, mix(col.b, b, half(0.45)), col.a);
    }

    float dEdge = min(min(fragCoord.x, res.x - fragCoord.x), min(fragCoord.y, res.y - fragCoord.y));
    float rim = (1.0 - smoothstep(0.0, 18.0, dEdge)) * innerGlow;
    half3 lit = min(col.rgb + half3(half(rim * 0.38)), half3(half(1.0)));
    return half4(lit, col.a);
}
"""

@Composable
fun LiquidGlassBackdropLayer(
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    backdropOverride: ImageBitmap? = null
) {
    val backdrop = LocalBackdropBlur.current
    val distortion = LocalLiquidDistortion.current.coerceIn(0f, 100f)
    val freq = LocalLiquidNoiseFreq.current.coerceIn(0.002f, 0.024f)
    val innerGlow = LocalLiquidInnerGlow.current.coerceIn(0f, 1f)
    val srcBmp = backdropOverride ?: backdrop.widgetBlurred ?: backdrop.wallpaper

    if (distortion <= 1f && innerGlow <= 0.05f) return

    var boxPos by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val agslEffect = remember(distortion, freq, innerGlow, boxSize) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && distortion > 1f && boxSize.width > 4 && boxSize.height > 4) {
            runCatching {
                val shader = RuntimeShader(LIQUID_GLASS_AGSL)
                shader.setFloatUniform("resolution", boxSize.width.toFloat(), boxSize.height.toFloat())
                shader.setFloatUniform("freq", freq)
                shader.setFloatUniform("strength", distortion)
                shader.setFloatUniform("innerGlow", innerGlow)
                RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
            }.getOrNull()
        } else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(cornerRadius))
            .onGloballyPositioned { coords ->
                boxPos = coords.positionInRoot()
                boxSize = coords.size
            }
    ) {
        if (srcBmp != null && agslEffect != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = agslEffect
                        clip = true
                    }
            ) {
                val rootW = backdrop.rootWidthPx.coerceAtLeast(1f)
                val rootH = backdrop.rootHeightPx.coerceAtLeast(1f)
                val bw = srcBmp.width.toFloat().coerceAtLeast(1f)
                val bh = srcBmp.height.toFloat().coerceAtLeast(1f)
                val cropScale = maxOf(rootW / bw, rootH / bh)
                val drawW = bw * cropScale
                val drawH = bh * cropScale
                val drawLeft = (rootW - drawW) / 2f - boxPos.x
                val drawTop = (rootH - drawH) / 2f - boxPos.y
                drawImage(
                    image = srcBmp,
                    dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                    dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                )
            }
        }

        // Soft Inset White Rim Shadow Glow (works on ALL Android versions & over translucent apps!)
        if (innerGlow > 0.05f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = (0.34f * innerGlow).coerceIn(0f, 0.55f)),
                            Color.White.copy(alpha = (0.04f * innerGlow).coerceIn(0f, 0.12f)),
                            Color.White.copy(alpha = (0.26f * innerGlow).coerceIn(0f, 0.45f))
                        )
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = (6.dp.toPx() * innerGlow).coerceIn(1f, 14f))
                )
            }
        }
    }
}
