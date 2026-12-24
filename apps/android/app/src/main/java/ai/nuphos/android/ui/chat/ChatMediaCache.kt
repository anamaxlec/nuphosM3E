package ai.nuphos.android.ui.chat

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import ai.nuphos.android.data.TransferDownloadFile
import ai.nuphos.android.data.TransferDownloadGroup
import ai.nuphos.android.data.TransferDownloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.LinkedHashMap
import java.util.Locale

/**
 * Process-wide media cache for chat & channel images, video first-frames, and transfer group
 * listings. Scrolling back to a transfer can reuse its bitmap synchronously after LazyColumn
 * disposes the item. Large inline images compute their cache keys on a background dispatcher.
 *
 * Cleared on account sign-out / identity reset in [ai.nuphos.android.NuphosApplication].
 */
internal object ChatMediaCache {
    private const val MAX_MEMORY_BYTES = 48 * 1024 * 1024 // 48 MiB cap
    private const val MAX_GROUP_ENTRIES = 512
    private const val MAX_DISK_BYTES = 150L * 1024L * 1024L // 150 MiB disk cap
    private const val DISK_DIR_NAME = "transfer-media-v1"

    private val memoryBudgetBytes: Int = run {
        val eighthHeap = (Runtime.getRuntime().maxMemory() / 8L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        eighthHeap.coerceIn(8 * 1024 * 1024, MAX_MEMORY_BYTES)
    }

    private val bitmapLock = Any()
    private var bitmapBytesUsed = 0L
    private val bitmaps = LinkedHashMap<String, ImageBitmap>(32, 0.75f, true)

    private val groupLock = Any()
    private data class CachedGroup(val files: List<TransferDownloadFile>, val expires: Instant)
    private val groups = LinkedHashMap<String, CachedGroup>(64, 0.75f, true)
    private val diskLock = Any()
    // Only commits add bytes. Replacements and evictions can overestimate until the next scan.
    private var diskUpperBound = MAX_DISK_BYTES

    private fun bitmapByteSize(bitmap: ImageBitmap): Long =
        (bitmap.width.toLong() * bitmap.height.toLong() * 4L).coerceAtLeast(1L)

    /** Volatile query parameters used in signed URLs that must not bust image caches. */
    private val volatileQueryParams = setOf(
        "x-amz-algorithm",
        "x-amz-credential",
        "x-amz-date",
        "x-amz-expires",
        "x-amz-security-token",
        "x-amz-signature",
        "x-amz-signedheaders",
        "x-amz-content-sha256",
        "x-id",
        "signature",
        "expires",
        "googleaccessid",
        "policy",
        "key-pair-id",
        "sig",
        "se",
        "sp",
        "sv",
        "sr",
    )

    fun bitmapKey(stableKey: String, edge: Int): String = "$stableKey@$edge"

    /**
     * Produces a compact, deterministic cache key for [source]. Inline base64 data URIs are hashed
     * so multi-megabyte strings are never retained as map keys.
     */
    fun keyForSource(source: String): String = when {
        source.startsWith("data:", ignoreCase = true) -> "inline:${sha256Hex(source)}"
        source.startsWith("http://", ignoreCase = true) || source.startsWith("https://", ignoreCase = true) ->
            stableUrlKey(source).let { "url:" + if (it.length > 256) sha256Hex(it) else it }
        source.length > 256 -> "inline:${sha256Hex(source)}"
        else -> "src:$source"
    }

    /**
     * Strips short-lived signing query parameters from [url] while preserving resource-identifying
     * path and query segments so refreshed presigned URLs hit the same memory and disk cache entry.
     */
    fun stableUrlKey(url: String): String {
        val trimmed = url.trim()
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return trimmed
        val rawQuery = parsed.rawQuery ?: return trimmed
        val kept = rawQuery.split('&')
            .filter { it.isNotEmpty() }
            .filterNot { pair ->
                val name = pair.substringBefore('=').lowercase(Locale.ROOT)
                name in volatileQueryParams
            }
        val base = buildString {
            parsed.scheme?.let { append(it).append("://") }
            parsed.rawAuthority?.let { append(it) }
            parsed.rawPath?.let { append(it) }
            if (kept.isNotEmpty()) append('?').append(kept.joinToString("&"))
        }
        return base.ifEmpty { trimmed }
    }

    fun getBitmap(key: String): ImageBitmap? = synchronized(bitmapLock) { bitmaps[key] }

    fun putBitmap(key: String, bitmap: ImageBitmap) {
        val addedBytes = bitmapByteSize(bitmap)
        synchronized(bitmapLock) {
            bitmaps.remove(key)?.let { old -> bitmapBytesUsed -= bitmapByteSize(old) }
            if (addedBytes <= memoryBudgetBytes) {
                bitmaps[key] = bitmap
                bitmapBytesUsed += addedBytes
                val iter = bitmaps.entries.iterator()
                while (bitmapBytesUsed > memoryBudgetBytes && iter.hasNext()) {
                    val eldest = iter.next()
                    if (eldest.key == key) break
                    bitmapBytesUsed -= bitmapByteSize(eldest.value)
                    iter.remove()
                }
            }
        }
    }

    private fun groupKey(scope: String, groupId: String): String = "$scope:$groupId"

    fun getGroupFiles(scope: String, groupId: String, now: Instant = Instant.now()): List<TransferDownloadFile>? =
        synchronized(groupLock) {
            val key = groupKey(scope, groupId)
            val group = groups[key] ?: return@synchronized null
            if (group.expires.isAfter(now)) group.files else {
                groups.remove(key)
                null
            }
        }

    // A partial listing is useful right away, but must not hide later arrivals on the next visit.
    fun readyFiles(scope: String, groupId: String, group: TransferDownloadGroup): List<TransferDownloadFile> {
        val files = group.readyFiles(groupId)
        synchronized(groupLock) {
            val key = groupKey(scope, groupId)
            if (files.isEmpty() || files.size != group.files.size) groups.remove(key)
            else groups[key] = CachedGroup(files, Instant.parse(group.expiresAt))
            val iter = groups.entries.iterator()
            while (groups.size > MAX_GROUP_ENTRIES && iter.hasNext()) {
                iter.next()
                iter.remove()
            }
        }
        return files
    }

    fun diskDir(context: Context): File = File(context.cacheDir, DISK_DIR_NAME).apply { mkdirs() }

    /** Deterministic disk cache file for a transfer media item; null if not yet cached on disk. */
    fun existingDiskFile(context: Context, scope: String, itemKey: String): File? {
        val file = targetDiskFile(context, scope, itemKey)
        return if (file.isFile && file.length() > 0L) {
            file.setLastModified(System.currentTimeMillis())
            file
        } else null
    }

    /** Never publish a broken download. A corrupt disk hit gets one fresh read. */
    suspend fun loadImage(
        context: Context, scope: String, itemKey: String, edge: Int, downloads: TransferDownloads,
        allowed: () -> Boolean, fresh: suspend () -> TransferDownloadFile,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        check(allowed())
        existingDiskFile(context, scope, itemKey)?.let { cached ->
            val bitmap = MessageImageDecoder.decodeFile(cached, edge)
            check(allowed())
            if (bitmap != null) return@withContext bitmap
            deleteDiskFile(context, scope, itemKey)
        }
        val remote = fresh()
        val temp = File.createTempFile("image-", ".tmp", diskDir(context))
        try {
            temp.outputStream().use { downloads.copy(remote, it, allowed) }
            val bitmap = MessageImageDecoder.decodeFile(temp, edge) ?: return@withContext null
            check(allowed())
            // A failed cache write should not discard an already decoded image.
            try {
                commitDiskFile(context, scope, itemKey, temp)
            } catch (_: java.io.IOException) {
                check(allowed())
            }
            bitmap
        } finally {
            temp.delete()
        }
    }

    /** Publishes a complete file from the same cache directory, then enforces the disk budget. */
    fun commitDiskFile(context: Context, scope: String, itemKey: String, tempFile: File): File {
        val target = targetDiskFile(context, scope, itemKey)
        synchronized(diskLock) {
            target.parentFile?.mkdirs()
            // The Android cache uses a same-directory rename. Never expose a partial copy.
            if (!tempFile.renameTo(target)) throw java.io.IOException("Could not cache attachment")
            target.setLastModified(System.currentTimeMillis())
            diskUpperBound += target.length()
            if (diskUpperBound > MAX_DISK_BYTES) trimDiskLocked(target)
        }
        return target
    }

    fun deleteDiskFile(context: Context, scope: String, itemKey: String) {
        synchronized(diskLock) {
            targetDiskFile(context, scope, itemKey).delete()
        }
    }

    fun clearMemory() {
        synchronized(bitmapLock) {
            bitmaps.clear()
            bitmapBytesUsed = 0L
        }
        synchronized(groupLock) { groups.clear() }
    }

    fun clearAll(context: Context) {
        clearMemory()
        synchronized(diskLock) {
            diskUpperBound = if (File(context.cacheDir, DISK_DIR_NAME).deleteRecursively()) 0L else MAX_DISK_BYTES
        }
    }

    private fun targetDiskFile(context: Context, scope: String, itemKey: String): File {
        val name = sha256Hex("$scope:$itemKey")
        return File(diskDir(context), "$name.bin")
    }

    private fun trimDiskLocked(latest: File) {
        // Other transfers may still be writing their temporary files.
        val files = latest.parentFile?.listFiles()?.filter { it.isFile && it.extension == "bin" } ?: return
        diskUpperBound = files.sumOf { it.length() }
        if (diskUpperBound <= MAX_DISK_BYTES) return
        // Read each mtime just once rather than issuing stat calls inside the comparator.
        for ((oldest, _) in files.map { it to it.lastModified() }.sortedBy { it.second }) {
            if (diskUpperBound <= MAX_DISK_BYTES * 3 / 4) break
            if (oldest == latest) continue
            val len = oldest.length()
            if (oldest.delete()) diskUpperBound -= len
        }
    }

    internal fun sha256Hex(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .toHexString()
}
