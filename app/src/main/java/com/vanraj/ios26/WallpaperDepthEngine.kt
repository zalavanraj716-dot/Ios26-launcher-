package com.vanraj.ios26

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class BackdropBlurData(
    val wallpaper: ImageBitmap? = null,
    val widgetBlurred: ImageBitmap? = null,
    val ccTileBlurred: ImageBitmap? = null,
    val rootWidthPx: Float = 1f,
    val rootHeightPx: Float = 1f
)

val LocalBackdropBlur = compositionLocalOf { BackdropBlurData() }

object WallpaperStore {
    private const val WALLPAPER_FILE = "ios26_wallpaper.jpg"
    private const val CUTOUT_FILE = "ios26_depth_cutout.png"

    fun savePickedWallpaper(context: Context, uri: Uri): Boolean = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return false
        val maxH = 1600
        val scaled = if (raw.height > maxH) {
            val w = (raw.width.toFloat() * maxH / raw.height).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, w, maxH, true)
        } else raw
        FileOutputStream(File(context.filesDir, WALLPAPER_FILE)).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        if (scaled !== raw) scaled.recycle()
        raw.recycle()
        true
    }.getOrDefault(false)

    fun saveCustomDepthCutout(context: Context, uri: Uri): Boolean = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return false
        val maxH = 1600
        val scaled = if (raw.height > maxH) {
            val w = (raw.width.toFloat() * maxH / raw.height).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, w, maxH, true)
        } else raw
        FileOutputStream(File(context.filesDir, CUTOUT_FILE)).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (scaled !== raw) scaled.recycle()
        raw.recycle()
        true
    }.getOrDefault(false)

    fun clearCustomDepthCutout(context: Context) {
        runCatching { File(context.filesDir, CUTOUT_FILE).delete() }
    }

    fun hasSavedWallpaper(context: Context): Boolean = File(context.filesDir, WALLPAPER_FILE).exists()
    fun hasCustomCutout(context: Context): Boolean = File(context.filesDir, CUTOUT_FILE).exists()

    fun loadWallpaperBitmap(context: Context): Bitmap? = runCatching {
        val f = File(context.filesDir, WALLPAPER_FILE)
        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }.getOrNull()

    fun loadCustomCutoutBitmap(context: Context): Bitmap? = runCatching {
        val f = File(context.filesDir, CUTOUT_FILE)
        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }.getOrNull()

    // Fast O(1)-per-pixel 3-pass sliding box blur (works smoothly on every Android device)
    fun createBlurredBitmap(src: Bitmap, radiusDp: Float): Bitmap {
        val targetW = 240
        val targetH = (src.height.toFloat() * targetW / src.width.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(src, targetW, targetH, true)
        val r = (radiusDp * 0.42f).roundToInt().coerceIn(0, 36)
        if (r <= 0) return small

        val w = small.width
        val h = small.height
        val pix = IntArray(w * h)
        small.getPixels(pix, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)

        repeat(3) {
            boxBlurH(pix, tmp, w, h, r)
            boxBlurV(tmp, pix, w, h, r)
        }
        small.setPixels(pix, 0, w, 0, 0, w, h)
        return small
    }

    private fun boxBlurH(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            var sr = 0; var sg = 0; var sb = 0
            for (i in -r..r) {
                val c = src[row + i.coerceIn(0, w - 1)]
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val addC = src[row + (x + r + 1).coerceAtMost(w - 1)]
                val remC = src[row + (x - r).coerceAtLeast(0)]
                sr += ((addC ushr 16) and 0xFF) - ((remC ushr 16) and 0xFF)
                sg += ((addC ushr 8) and 0xFF) - ((remC ushr 8) and 0xFF)
                sb += (addC and 0xFF) - (remC and 0xFF)
            }
        }
    }

    private fun boxBlurV(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (x in 0 until w) {
            var sr = 0; var sg = 0; var sb = 0
            for (i in -r..r) {
                val c = src[i.coerceIn(0, h - 1) * w + x]
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val addC = src[(y + r + 1).coerceAtMost(h - 1) * w + x]
                val remC = src[(y - r).coerceAtLeast(0) * w + x]
                sr += ((addC ushr 16) and 0xFF) - ((remC ushr 16) and 0xFF)
                sg += ((addC ushr 8) and 0xFF) - ((remC ushr 8) and 0xFF)
                sb += (addC and 0xFF) - (remC and 0xFF)
            }
        }
    }

    // Automatic subject cutout for Lock Screen Depth Effect (peels sky/background from top & upper sides)
    fun createAutoDepthCutout(src: Bitmap, sensitivity: Float): Bitmap {
        val w = 480
        val h = (src.height.toFloat() * w / src.width.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
        val bmp = Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val sens = sensitivity.coerceIn(0.05f, 1f)
        val borderThresh = (48 + sens * 185).roundToInt()
        val neighborThresh = (16 + sens * 38).roundToInt()
        val maxBgY = (h * (0.48f + sens * 0.22f)).roundToInt().coerceIn(1, h - 1)

        // Sample border background palette from top & upper left/right edges
        val samples = ArrayList<Int>(48)
        for (x in 0 until w step max(1, w / 16)) samples.add(pixels[x])
        for (y in 0 until maxBgY step max(1, maxBgY / 12)) {
            samples.add(pixels[y * w])
            samples.add(pixels[y * w + (w - 1)])
        }

        val isBg = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun pushIfNew(idx: Int) {
            if (!isBg[idx]) {
                isBg[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) pushIfNew(x)
        for (y in 0 until (maxBgY * 0.85f).roundToInt()) {
            pushIfNew(y * w)
            pushIfNew(y * w + (w - 1))
        }

        fun colorDist(c1: Int, c2: Int): Int {
            return abs(((c1 ushr 16) and 0xFF) - ((c2 ushr 16) and 0xFF)) +
                abs(((c1 ushr 8) and 0xFF) - ((c2 ushr 8) and 0xFF)) +
                abs((c1 and 0xFF) - (c2 and 0xFF))
        }

        fun matchesBorderPalette(c: Int): Boolean {
            for (i in 0 until samples.size) {
                if (colorDist(c, samples[i]) <= borderThresh) return true
            }
            return false
        }

        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)

        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % w
            val cy = cur / w
            val curColor = pixels[cur]
            for (d in 0..3) {
                val nx = cx + dx[d]
                val ny = cy + dy[d]
                if (nx !in 0 until w || ny !in 0 until maxBgY) continue
                val nIdx = ny * w + nx
                if (isBg[nIdx]) continue
                val nColor = pixels[nIdx]
                if (matchesBorderPalette(nColor) || colorDist(curColor, nColor) <= neighborThresh) {
                    isBg[nIdx] = true
                    queue[tail++] = nIdx
                }
            }
        }

        // Only keep the cutout in the upper/mid clock-overlap zone (below 62% we make transparent so widgets stay crisp)
        val alphaMap = IntArray(w * h) { i ->
            val y = i / w
            if (isBg[i] || y > (h * 0.68f).roundToInt()) 0 else 255
        }

        // Feather cutout edges softly around subject head & shoulders
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val a = (alphaMap[idx] * 2 + alphaMap[idx - 1] + alphaMap[idx + 1] + alphaMap[idx - w] + alphaMap[idx + w]) / 6
                val rgb = pixels[idx] and 0x00FFFFFF
                pixels[idx] = (a.coerceIn(0, 255) shl 24) or rgb
            }
        }
        // Clear top border strip
        for (x in 0 until w) pixels[x] = pixels[x] and 0x00FFFFFF

        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }
}
