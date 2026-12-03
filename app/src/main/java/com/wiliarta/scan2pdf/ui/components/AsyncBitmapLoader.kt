package com.wiliarta.scan2pdf.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/**
 * Cache memori bitmap terikat (maks 24 MB atau 1/8 heap) dengan format RGB_565
 * agar gulir daftar/kisi 80 halaman tidak memicu OOM atau dekode berulang.
 */
object BitmapMemoryCache {
    private val maxCacheKb: Int = minOf(
        (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(4096),
        24 * 1024
    )

    private val lru = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): Bitmap? {
        val bmp = lru.get(key)
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            lru.put(key, bitmap)
        }
    }

    fun trimHalf() {
        lru.trimToSize(maxCacheKb / 2)
    }

    fun clear() {
        lru.evictAll()
    }
}

private fun calculateSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var sample = 1
    val largest = max(width, height)
    if (largest > maxDim) {
        val half = largest / 2
        while ((half / sample) >= maxDim) {
            sample *= 2
        }
    }
    return sample
}

/**
 * Memuat dan mendekode file bitmap secara asinkron di Dispatchers.IO dengan format hemat RAM (RGB_565),
 * batas dimensi maksimal, dan LruCache agar gulir hingga 80 halaman tetap ringan.
 */
@Composable
fun rememberAsyncImageBitmap(
    filePath: String?,
    inSampleSize: Int = 1,
    maxDimensionPx: Int = 1600
): ImageBitmap? {
    val safeSample = inSampleSize.coerceAtLeast(1)
    val safeMaxDim = maxDimensionPx.coerceAtLeast(120)
    val cacheKey = "${filePath.orEmpty()}|$safeSample|$safeMaxDim"

    val state by produceState<ImageBitmap?>(initialValue = null, key1 = cacheKey) {
        value = if (filePath.isNullOrBlank()) {
            null
        } else {
            val cached = BitmapMemoryCache.get(cacheKey)
            if (cached != null) {
                cached.asImageBitmap()
            } else {
                withContext(Dispatchers.IO) {
                    try {
                        val file = File(filePath)
                        if (!file.exists()) return@withContext null

                        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                        val dimSample = calculateSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, safeMaxDim)
                        var effectiveSample = maxOf(safeSample, dimSample)

                        var decoded: Bitmap? = null
                        for (attempt in 0..2) {
                            try {
                                val opts = BitmapFactory.Options().apply {
                                    this.inSampleSize = effectiveSample
                                    this.inPreferredConfig = Bitmap.Config.RGB_565
                                }
                                decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
                                if (decoded != null) break
                            } catch (_: OutOfMemoryError) {
                                BitmapMemoryCache.clear()
                                effectiveSample *= 2
                            }
                        }

                        if (decoded != null) {
                            BitmapMemoryCache.put(cacheKey, decoded)
                            decoded.asImageBitmap()
                        } else {
                            null
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
    }
    return state
}
