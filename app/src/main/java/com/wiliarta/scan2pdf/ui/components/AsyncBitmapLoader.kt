package com.wiliarta.scan2pdf.ui.components

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Memuat dan mendekode berkas bitmap secara asinkron di Dispatchers.IO
 * agar proses gulir daftar atau kisi hingga 80 halaman tetap mulus tanpa membebani main thread.
 */
@Composable
fun rememberAsyncImageBitmap(
    filePath: String?,
    inSampleSize: Int = 1
): ImageBitmap? {
    val safeSample = inSampleSize.coerceAtLeast(1)
    val state by produceState<ImageBitmap?>(initialValue = null, key1 = filePath, key2 = safeSample) {
        value = if (filePath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val file = File(filePath)
                    if (!file.exists()) return@withContext null
                    val opts = BitmapFactory.Options().apply {
                        this.inSampleSize = safeSample
                    }
                    BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    return state
}
