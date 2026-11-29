package com.vanraj.ios26

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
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

    private fun decodeOrientedBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }
    }.getOrNull()

    fun savePickedWallpaper(context: Context, uri: Uri): Boolean = runCatching {
        val raw = decodeOrientedBitmap(context, uri) ?: return false
        val maxH = 1600
        val scaled = if (raw.height > maxH) {
            val w = (raw.width.toFloat() * maxH / raw.height).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, w, maxH, true)
        } else raw
        FileOutputStream(File(context.filesDir, WALLPAPER_FILE)).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        // Clear any old custom PNG cutout so fresh exact-aligned AI Depth runs on the new wallpaper
        clearCustomDepthCutout(context)
        if (scaled !== raw) scaled.recycle()
        raw.recycle()
        true
    }.getOrDefault(false)

    fun saveCustomDepthCutout(context: Context, uri: Uri): Boolean = runCatching {
        val raw = decodeOrientedBitmap(context, uri) ?: return false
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

    fun loadWallpaperBitmap(context: Context): Bitmap? {
        val saved = runCatching {
            val f = File(context.filesDir, WALLPAPER_FILE)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }.getOrNull()
        if (saved != null) return saved
        return runCatching {
            WallpaperManager.getInstance(context).drawable?.toBitmap()
        }.getOrNull()
    }

    fun loadCustomCutoutBitmap(context: Context): Bitmap? = runCatching {
        val f = File(context.filesDir, CUTOUT_FILE)
        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }.getOrNull()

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
                sr += (c ushr 16) and 0xFF; sg += (c ushr 8) and 0xFF; sb += c and 0xFF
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
                sr += (c ushr 16) and 0xFF; sg += (c ushr 8) and 0xFF; sb += c and 0xFF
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

    suspend fun createBestDepthCutout(src: Bitmap, sensitivity: Float): Bitmap {
        val aiCutout = runMlKitPersonCutout(src, sensitivity)
        if (aiCutout != null) return aiCutout
        return createAutoDepthCutout(src, sensitivity)
    }

    // Exact-aspect-ratio ML Kit cutout (100% pixel-aligned with wallpaper, full body with no knee cutoff)
    private suspend fun runMlKitPersonCutout(src: Bitmap, sensitivity: Float): Bitmap? = suspendCancellableCoroutine { cont ->
        runCatching {
            val maxSide = 820
            val workBmp = if (max(src.width, src.height) > maxSide) {
                val ratio = maxSide.toFloat() / max(src.width, src.height).toFloat()
                Bitmap.createScaledBitmap(
                    src,
                    (src.width * ratio).roundToInt().coerceAtLeast(1),
                    (src.height * ratio).roundToInt().coerceAtLeast(1),
                    true
                )
            } else src

            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .enableRawSizeMask()
                .build()
            val segmenter = Segmentation.getClient(options)
            val input = InputImage.fromBitmap(workBmp, 0)

            segmenter.process(input)
                .addOnSuccessListener { mask ->
                    val result = runCatching {
                        val mw = mask.width
                        val mh = mask.height
                        val buf = mask.buffer
                        buf.rewind()
                        val maskFloats = FloatArray(mw * mh)
                        for (i in 0 until mw * mh) {
                            maskFloats[i] = if (buf.remaining() >= 4) buf.float else 0f
                        }

                        val w = workBmp.width
                        val h = workBmp.height
                        val pixels = IntArray(w * h)
                        workBmp.getPixels(pixels, 0, w, 0, 0, w, h)
                        val alphas = IntArray(w * h)

                        val minConf = (0.78f - sensitivity.coerceIn(0.05f, 1f) * 0.58f).coerceIn(0.14f, 0.78f)
                        var fgCount = 0
                        for (y in 0 until h) {
                            val my = (y * mh / h).coerceIn(0, mh - 1)
                            val row = y * w
                            val mRow = my * mw
                            for (x in 0 until w) {
                                val mx = (x * mw / w).coerceIn(0, mw - 1)
                                val conf = maskFloats[mRow + mx]
                                val a = if (conf <= minConf) 0
                                else (((conf - minConf) / (1f - minConf)).coerceIn(0f, 1f) * 255f).roundToInt()
                                alphas[row + x] = a
                                if (a > 110) fgCount++
                            }
                        }

                        if (fgCount > (w * h * 0.015f)) {
                            // Soft anti-aliased edge smoothing around hair & shoulders
                            for (y in 1 until h - 1) {
                                val row = y * w
                                for (x in 1 until w - 1) {
                                    val idx = row + x
                                    val smoothA = (alphas[idx] * 2 + alphas[idx - 1] + alphas[idx + 1] + alphas[idx - w] + alphas[idx + w]) / 6
                                    pixels[idx] = (smoothA.coerceIn(0, 255) shl 24) or (pixels[idx] and 0x00FFFFFF)
                                }
                            }
                            for (x in 0 until w) {
                                pixels[x] = pixels[x] and 0x00FFFFFF
                                pixels[(h - 1) * w + x] = (alphas[(h - 1) * w + x] shl 24) or (pixels[(h - 1) * w + x] and 0x00FFFFFF)
                            }
                            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                                setPixels(pixels, 0, w, 0, 0, w, h)
                            }
                        } else null
                    }.getOrNull()

                    runCatching { segmenter.close() }
                    if (workBmp !== src) workBmp.recycle()
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener {
                    runCatching { segmenter.close() }
                    if (workBmp !== src) workBmp.recycle()
                    if (cont.isActive) cont.resume(null)
                }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    fun createAutoDepthCutout(src: Bitmap, sensitivity: Float): Bitmap {
        val w = 480
        val h = (src.height.toFloat() * w / src.width.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
        val bmp = Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val sens = sensitivity.coerceIn(0.05f, 1f)
        val borderThresh = (48 + sens * 185).roundToInt()
        val neighborThresh = (16 + sens * 38).roundToInt()
        val maxBgY = (h * (0.50f + sens * 0.25f)).roundToInt().coerceIn(1, h - 1)
        val samples = ArrayList<Int>(48)
        for (x in 0 until w step max(1, w / 16)) samples.add(pixels[x])
        for (y in 0 until maxBgY step max(1, maxBgY / 12)) {
            samples.add(pixels[y * w]); samples.add(pixels[y * w + (w - 1)])
        }
        val isBg = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0; var tail = 0
        fun pushIfNew(idx: Int) { if (!isBg[idx]) { isBg[idx] = true; queue[tail++] = idx } }
        for (x in 0 until w) pushIfNew(x)
        for (y in 0 until (maxBgY * 0.85f).roundToInt()) { pushIfNew(y * w); pushIfNew(y * w + (w - 1)) }
        fun colorDist(c1: Int, c2: Int) = abs(((c1 ushr 16) and 0xFF) - ((c2 ushr 16) and 0xFF)) +
            abs(((c1 ushr 8) and 0xFF) - ((c2 ushr 8) and 0xFF)) + abs((c1 and 0xFF) - (c2 and 0xFF))
        fun matchesBorder(c: Int): Boolean { for (i in 0 until samples.size) if (colorDist(c, samples[i]) <= borderThresh) return true; return false }
        val dx = intArrayOf(1, -1, 0, 0); val dy = intArrayOf(0, 0, 1, -1)
        while (head < tail) {
            val cur = queue[head++]; val cx = cur % w; val cy = cur / w; val curColor = pixels[cur]
            for (d in 0..3) {
                val nx = cx + dx[d]; val ny = cy + dy[d]
                if (nx !in 0 until w || ny !in 0 until maxBgY) continue
                val nIdx = ny * w + nx
                if (isBg[nIdx]) continue
                val nColor = pixels[nIdx]
                if (matchesBorder(nColor) || colorDist(curColor, nColor) <= neighborThresh) { isBg[nIdx] = true; queue[tail++] = nIdx }
            }
        }
        val alphaMap = IntArray(w * h) { i -> if (isBg[i]) 0 else 255 }
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val a = (alphaMap[idx] * 2 + alphaMap[idx - 1] + alphaMap[idx + 1] + alphaMap[idx - w] + alphaMap[idx + w]) / 6
                pixels[idx] = (a.coerceIn(0, 255) shl 24) or (pixels[idx] and 0x00FFFFFF)
            }
        }
        for (x in 0 until w) pixels[x] = pixels[x] and 0x00FFFFFF
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }
}
