package com.mh.starrailcheckin.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import java.io.InputStream

/**
 * 带边界预采样的位图解码工具。
 *
 * 大图（立绘、远程头像/封面）若直接全尺寸解码，会先在内存里铺开整张原图再缩放，
 * 内存峰值偏高。这里先以 [BitmapFactory.Options.inJustDecodeBounds] 只读宽高，
 * 按目标长边算出 2 的幂次 [BitmapFactory.Options.inSampleSize]，再二次采样解码，
 * 避免解码瞬间加载整张原图。
 */
object BitmapSampler {

    /** 按目标长边计算 inSampleSize（2 的幂，采样后长边仍尽量不小于目标值）。 */
    private fun sampleSize(outW: Int, outH: Int, reqEdge: Int): Int {
        if (reqEdge <= 0 || outW <= 0 || outH <= 0) return 1
        var sample = 1
        val longEdge = maxOf(outW, outH)
        while (longEdge / sample / 2 >= reqEdge) sample *= 2
        return sample
    }

    /** 解码本地文件，按目标长边预采样；失败返回 null。 */
    fun decodeFile(path: String, reqEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqEdge)
        }
        return runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
    }

    /** 解码字节数组（网络响应先 readBytes 后走这里），按目标长边预采样；失败返回 null。 */
    fun decodeByteArray(data: ByteArray, reqEdge: Int): Bitmap? {
        if (data.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqEdge)
        }
        return runCatching { BitmapFactory.decodeByteArray(data, 0, data.size, opts) }.getOrNull()
    }

    /**
     * 解码流：支持 mark/reset 的流（assets、本地文件流）先读边界再采样；
     * 不支持重置的流退化为直接解码（调用方应优先把网络流读成字节数组走 [decodeByteArray]）。
     */
    /**
     * 裁掉位图四周的透明边距，再居中放回正方形画布。
     *
     * 部分网络头像/图标在方形画布内主体偏小、四周留透明边，CENTER_CROP 只能按画布裁切，
     * 无法消除透明边，导致主体在圆框/方框内缩成一团。这里按 alpha 阈值找出非透明边界，
     * 裁掉空白后补少量内边距并贴回正方形，使主体撑满容器。
     *
     * 无 alpha 通道（不透明 JPEG 等）或全透明时原样返回，不做裁剪。
     *
     * @param threshold alpha 低于该值视为透明边。
     * @param padFrac 裁剪后相对主体长边补充的内边距比例（避免发丝/贴边被切掉）。
     */
    fun trimTransparent(src: Bitmap, threshold: Int = 24, padFrac: Float = 0.08f): Bitmap {
        if (!src.hasAlpha()) return src
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w; var minY = h; var maxX = -1; var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val alpha = (pixels[row + x] ushr 24) and 0xFF
                if (alpha > threshold) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < 0 || maxY < 0) return src
        val cropW = maxX - minX + 1
        val cropH = maxY - minY + 1
        val pad = (maxOf(cropW, cropH) * padFrac).toInt().coerceAtLeast(0)
        val left = (minX - pad).coerceAtLeast(0)
        val top = (minY - pad).coerceAtLeast(0)
        val right = (maxX + pad + 1).coerceAtMost(w)
        val bottom = (maxY + pad + 1).coerceAtMost(h)
        val cropW2 = (right - left).coerceAtLeast(1)
        val cropH2 = (bottom - top).coerceAtLeast(1)
        val cropped = if (left == 0 && top == 0 && cropW2 == w && cropH2 == h) src
        else Bitmap.createBitmap(src, left, top, cropW2, cropH2)
        val side = maxOf(cropW2, cropH2)
        if (cropped === src && cropW2 == w && cropH2 == h) return src
        val canvas = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        Canvas(canvas).drawBitmap(cropped, (side - cropW2) / 2f, (side - cropH2) / 2f, null)
        if (cropped !== src) cropped.recycle()
        return canvas
    }

    fun decodeStream(stream: InputStream, reqEdge: Int): Bitmap? {
        if (stream.markSupported()) {
            runCatching {
                stream.mark(Int.MAX_VALUE)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, bounds)
                stream.reset()
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqEdge)
                    }
                    BitmapFactory.decodeStream(stream, null, opts)
                } else {
                    stream.reset()
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { return it }
        }
        return runCatching { BitmapFactory.decodeStream(stream) }.getOrNull()
    }
}
