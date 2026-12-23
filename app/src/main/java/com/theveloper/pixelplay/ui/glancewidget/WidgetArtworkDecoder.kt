package com.theveloper.pixelplay.ui.glancewidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.theveloper.pixelplay.data.model.PlayerInfo
import com.theveloper.pixelplay.utils.AlbumArtUtils
import com.theveloper.pixelplay.utils.ArtworkTransportSanitizer
import com.theveloper.pixelplay.utils.LocalArtworkUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

private val SUPPORTED_WIDGET_LOCAL_ARTWORK_SCHEMES = setOf(
    "content",
    "file",
    "android.resource",
    LocalArtworkUri.SCHEME,
)

internal fun decodeWidgetAlbumArtBitmap(
    context: Context,
    rawUri: String,
    targetWidthPx: Int,
    targetHeightPx: Int,
): Bitmap? {
    val isLocalArtworkUri = LocalArtworkUri.isLocalArtworkUri(rawUri)
    val uri = runCatching { Uri.parse(rawUri) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase()
    val isSupportedLocalUri = isLocalArtworkUri ||
        scheme in SUPPORTED_WIDGET_LOCAL_ARTWORK_SCHEMES ||
        (scheme.isNullOrBlank() && rawUri.startsWith("/"))
    if (!isSupportedLocalUri) {
        return null
    }

    val appContext = context.applicationContext
    val encodedBytes = AlbumArtUtils.openArtworkInputStream(appContext, uri)?.use { input ->
        readBytesCapped(input, ArtworkTransportSanitizer.WIDGET_CONFIG.sourceBytesLimit)
    } ?: return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(encodedBytes, 0, encodedBytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
    }

    val safeTargetWidthPx = targetWidthPx.coerceAtLeast(1)
    val safeTargetHeightPx = targetHeightPx.coerceAtLeast(1)
    var inSampleSize = 1
    if (bounds.outHeight > safeTargetHeightPx || bounds.outWidth > safeTargetWidthPx) {
        val halfHeight = bounds.outHeight / 2
        val halfWidth = bounds.outWidth / 2
        while (
            halfHeight / inSampleSize >= safeTargetHeightPx &&
            halfWidth / inSampleSize >= safeTargetWidthPx
        ) {
            inSampleSize *= 2
        }
    }

    return BitmapFactory.decodeByteArray(
        encodedBytes,
        0,
        encodedBytes.size,
        BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inJustDecodeBounds = false
        }
    )
}

private fun readBytesCapped(input: java.io.InputStream, maxBytes: Int): ByteArray? {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var totalRead = 0
    while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        totalRead += read
        if (totalRead > maxBytes) return null
        output.write(buffer, 0, read)
    }
    return output.toByteArray().takeIf { it.isNotEmpty() }
}

/**
 * Pre-decodes widget album art into [AlbumArtBitmapCache] on [Dispatchers.IO]
 * before Glance enters [androidx.glance.appwidget.provideContent] composition.
 */
internal suspend fun warmWidgetAlbumArtCache(
    context: Context,
    playerInfo: PlayerInfo,
    targetSizesPx: List<Pair<Int, Int>>,
) = withContext(Dispatchers.IO) {
    val validSizes = targetSizesPx
        .map { (w, h) -> w.coerceAtLeast(0) to h.coerceAtLeast(0) }
        .filter { (w, h) -> w > 0 && h > 0 }
        .distinct()
    if (validSizes.isEmpty()) return@withContext

    val bitmapData = playerInfo.albumArtBitmapData
    if (bitmapData != null) {
        val baseKey = AlbumArtBitmapCache.getKey(bitmapData)
        for ((targetWidthPx, targetHeightPx) in validSizes) {
            val cacheKey = "$baseKey:${targetWidthPx}x${targetHeightPx}"
            if (AlbumArtBitmapCache.getBitmap(cacheKey) != null) continue
            try {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bitmapData, 0, bitmapData.size, options)
                var inSampleSize = 1
                if (options.outHeight > targetHeightPx || options.outWidth > targetWidthPx) {
                    val halfHeight = options.outHeight / 2
                    val halfWidth = options.outWidth / 2
                    while (
                        halfHeight / inSampleSize >= targetHeightPx &&
                        halfWidth / inSampleSize >= targetWidthPx
                    ) {
                        inSampleSize *= 2
                    }
                }
                options.inSampleSize = inSampleSize
                options.inJustDecodeBounds = false
                BitmapFactory.decodeByteArray(bitmapData, 0, bitmapData.size, options)?.let {
                    AlbumArtBitmapCache.putBitmap(cacheKey, it)
                }
            } catch (e: Exception) {
                Timber.tag("WidgetArtworkDecoder").e(e, "Error pre-decoding widget bitmap")
            }
        }
        return@withContext
    }

    val rawUri = playerInfo.albumArtUri ?: return@withContext
    for ((targetWidthPx, targetHeightPx) in validSizes) {
        val cacheKey = "uri:$rawUri:${targetWidthPx}x${targetHeightPx}"
        if (AlbumArtBitmapCache.getBitmap(cacheKey) != null) continue
        decodeWidgetAlbumArtBitmap(
            context = context,
            rawUri = rawUri,
            targetWidthPx = targetWidthPx,
            targetHeightPx = targetHeightPx,
        )?.let {
            AlbumArtBitmapCache.putBitmap(cacheKey, it)
        }
    }
}
