package com.example.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.db.TrackEntity
import com.example.data.model.TrackCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

data class BundledAssetTrack(
    val title: String,
    val artist: String,
    val album: String,
    val category: TrackCategory,
    val durationMs: Long,
    val fileName: String,
    val audioUri: String,
    val coverUri: String?,
    val lyrics: String? = null
) {
    fun toTrackEntity(): TrackEntity = TrackEntity(
        title = title,
        artist = artist,
        album = album,
        category = category.name,
        durationMs = durationMs,
        fileName = fileName,
        audioUri = audioUri,
        coverUri = coverUri,
        lyrics = lyrics,
        dateAdded = System.currentTimeMillis()
    )
}

/**
 * Memindai file audio yang diletakkan developer langsung di folder:
 * app/src/main/assets/mp3/ (termasuk subfolder kategori).
 * Setiap file dimuat sebagai URI `asset:///mp3/...` dan diputar langsung oleh Media3 ExoPlayer.
 */
class AssetAudioScanner(private val context: Context) {

    private val supportedExtensions = setOf("mp3", "m4a", "wav", "ogg", "flac", "aac", "opus")

    suspend fun scanBundledTracks(): List<BundledAssetTrack> = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<Pair<String, String>>() // assetPath to folderName
        collectAssets(
            currentDir = ROOT_ASSET_DIR,
            folderName = "",
            output = discovered,
            maxDepth = 3,
            depth = 0
        )

        discovered.mapNotNull { (assetPath, folderName) ->
            readAssetMetadata(assetPath, folderName)
        }
    }

    private fun collectAssets(
        currentDir: String,
        folderName: String,
        output: MutableList<Pair<String, String>>,
        maxDepth: Int,
        depth: Int
    ) {
        if (depth > maxDepth) return
        val entries = try {
            context.assets.list(currentDir)
        } catch (_: Exception) {
            return
        } ?: return

        for (entry in entries) {
            if (entry.startsWith(".")) continue
            val fullPath = if (currentDir.isEmpty()) entry else "$currentDir/$entry"
            val ext = entry.substringAfterLast('.', "").lowercase()
            if (ext in supportedExtensions) {
                output += fullPath to folderName
            } else {
                // Check if entry is a subfolder
                val subList = try {
                    context.assets.list(fullPath)
                } catch (_: Exception) {
                    null
                }
                if (!subList.isNullOrEmpty()) {
                    collectAssets(
                        currentDir = fullPath,
                        folderName = entry,
                        output = output,
                        maxDepth = maxDepth,
                        depth = depth + 1
                    )
                }
            }
        }
    }

    private fun readAssetMetadata(assetPath: String, folderHint: String): BundledAssetTrack? {
        val fileName = assetPath.substringAfterLast('/')
        val baseName = fileName.substringBeforeLast('.').ifBlank { "Sholawat Bawaan" }
        val (parsedArtist, parsedTitle) = parseTitleAndArtist(baseName)

        var metaTitle: String? = null
        var metaArtist: String? = null
        var metaAlbum: String? = null
        var metaGenre: String? = null
        var durationMs = 0L
        var savedCoverPath: String? = extractEmbeddedArtwork(assetPath)?.let { bytes ->
            saveEmbeddedCover(bytes)
        }
        val retriever = MediaMetadataRetriever()
        try {
            val afd = context.assets.openFd(assetPath)
            afd.use {
                retriever.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                metaGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            }
        } catch (_: Exception) {
            // Even if metadata reading fails on a compressed or unusual file, keep the asset playable.
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val finalTitle = metaTitle?.takeIf { it.isNotBlank() }?.trim() ?: parsedTitle
        val finalArtist = metaArtist?.takeIf { it.isNotBlank() }?.trim() ?: parsedArtist
        val finalAlbum = when {
            folderHint.startsWith("Album Sholawat", ignoreCase = true) -> folderHint
            !metaAlbum.isNullOrBlank() -> metaAlbum!!.trim()
            folderHint.isNotBlank() -> folderHint
            else -> "Koleksi Bawaan"
        }

        val hint = listOfNotNull(metaGenre, finalAlbum, finalTitle, folderHint, fileName)
            .joinToString(" ")
        val category = TrackCategory.detectFromText(hint)

        val sidecarLyrics = readSidecarLyrics(assetPath)
            ?: com.example.data.db.InitialCatalog.createSeedTracks()
                .firstOrNull { it.fileName.equals(fileName, ignoreCase = true) }
                ?.lyrics

        val audioUri = Uri.Builder()
            .scheme("asset")
            .authority("")
            .path("/$assetPath")
            .build()
            .toString()

        return BundledAssetTrack(
            title = finalTitle,
            artist = finalArtist,
            album = finalAlbum,
            category = category,
            durationMs = durationMs,
            fileName = fileName,
            audioUri = audioUri,
            coverUri = savedCoverPath ?: category.defaultCoverKey,
            lyrics = sidecarLyrics
        )
    }

    private fun readSidecarLyrics(assetPath: String): String? {
        val basePath = assetPath.substringBeforeLast('.')
        for (ext in listOf("txt", "lrc")) {
            val candidate = "$basePath.$ext"
            try {
                context.assets.open(candidate).bufferedReader(Charsets.UTF_8).use { reader ->
                    val content = reader.readText().trim()
                    if (content.isNotEmpty()) return content
                }
            } catch (_: Exception) {
                // No sidecar lyrics file present for this asset.
            }
        }
        return null
    }

    private fun parseTitleAndArtist(rawName: String): Pair<String, String> {
        val cleaned = rawName
            .replace(Regex("^\\d+[\\s._-]+"), "")
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        val parts = cleaned.split(" - ", limit = 2)
        return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
            parts[0].trim() to parts[1].trim()
        } else {
            "SHOLAWAT KANG UBAY" to cleaned.ifBlank { "Sholawat Tanpa Judul" }
        }
    }

    private fun saveEmbeddedCover(bytes: ByteArray): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-1").digest(bytes)
            val hash = digest.joinToString("") { "%02x".format(it) }.take(16)
            val dir = File(context.filesDir, "covers").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "cover_$hash.jpg")
            if (!outFile.exists()) {
                outFile.writeBytes(bytes)
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun extractEmbeddedArtwork(assetPath: String): ByteArray? {
        val ext = assetPath.substringAfterLast('.', "").lowercase()
        if (ext != "mp3") return null
        return try {
            context.assets.open(assetPath).use { raw ->
                extractId3PictureBytes(BufferedInputStream(raw))
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts embedded JPEG/PNG artwork bytes directly from ID3v2 APIC/PIC frames in pure Kotlin,
     * completely avoiding MediaMetadataRetriever.getEmbeddedPicture() native JNI error logs.
     */
    private fun extractId3PictureBytes(input: InputStream): ByteArray? {
        val header = ByteArray(10)
        if (!readFully(input, header, 10)) return null
        if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
            return null
        }
        val majorVersion = header[3].toInt() and 0xFF
        val tagFlags = header[5].toInt() and 0xFF
        var remaining = readSyncSafeInt(header, 6)
        if (remaining <= 0) return null

        // Skip extended header if present (ID3v2.3 / v2.4)
        if ((majorVersion == 3 || majorVersion == 4) && (tagFlags and 0x40) != 0) {
            val extHeaderSizeBytes = ByteArray(4)
            if (!readFully(input, extHeaderSizeBytes, 4)) return null
            remaining -= 4
            val extSize = if (majorVersion == 4) {
                (readSyncSafeInt(extHeaderSizeBytes, 0) - 4).coerceAtLeast(0)
            } else {
                readBigEndianInt(extHeaderSizeBytes, 0).coerceAtLeast(0)
            }
            if (extSize > remaining || !skipFully(input, extSize.toLong())) return null
            remaining -= extSize
        }

        val frameHeaderSize = if (majorVersion == 2) 6 else 10
        val frameHeader = ByteArray(frameHeaderSize)

        while (remaining >= frameHeaderSize) {
            if (!readFully(input, frameHeader, frameHeaderSize)) return null
            remaining -= frameHeaderSize

            // Zero padding signals the end of ID3 frames
            if (frameHeader[0] == 0.toByte()) return null

            val frameSize = when (majorVersion) {
                2 -> ((frameHeader[3].toInt() and 0xFF) shl 16) or
                    ((frameHeader[4].toInt() and 0xFF) shl 8) or
                    (frameHeader[5].toInt() and 0xFF)
                4 -> readSyncSafeInt(frameHeader, 4)
                else -> readBigEndianInt(frameHeader, 4)
            }
            if (frameSize <= 0 || frameSize > remaining) return null

            val isPictureFrame = if (majorVersion == 2) {
                frameHeader[0] == 'P'.code.toByte() &&
                    frameHeader[1] == 'I'.code.toByte() &&
                    frameHeader[2] == 'C'.code.toByte() &&
                    frameSize > 10
            } else {
                frameHeader[0] == 'A'.code.toByte() &&
                    frameHeader[1] == 'P'.code.toByte() &&
                    frameHeader[2] == 'I'.code.toByte() &&
                    frameHeader[3] == 'C'.code.toByte() &&
                    frameSize > 16
            }

            if (isPictureFrame && frameSize <= MAX_ARTWORK_BYTES) {
                val payload = ByteArray(frameSize)
                if (!readFully(input, payload, frameSize)) return null
                return sliceImagePayload(payload, isId3v22 = (majorVersion == 2))
            }

            if (!skipFully(input, frameSize.toLong())) return null
            remaining -= frameSize
        }
        return null
    }

    private fun sliceImagePayload(payload: ByteArray, isId3v22: Boolean): ByteArray? {
        if (payload.size < 8) return null
        val encoding = payload[0].toInt() and 0xFF
        var pos = 1
        if (isId3v22) {
            pos += 3 // image format (e.g. "JPG", "PNG")
        } else {
            // Skip null-terminated MIME type string
            while (pos < payload.size && payload[pos] != 0.toByte()) pos++
            pos++
        }
        if (pos >= payload.size) return null
        pos++ // Skip picture type byte

        // Skip null-terminated description string (UTF-16 uses double-null terminator)
        if (encoding == 1 || encoding == 2) {
            while (pos + 1 < payload.size && !(payload[pos] == 0.toByte() && payload[pos + 1] == 0.toByte())) {
                pos += 2
            }
            pos += 2
        } else {
            while (pos < payload.size && payload[pos] != 0.toByte()) pos++
            pos++
        }
        if (pos >= payload.size) return null
        return payload.copyOfRange(pos, payload.size)
    }

    private fun readSyncSafeInt(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0x7F) shl 21) or
            ((buf[offset + 1].toInt() and 0x7F) shl 14) or
            ((buf[offset + 2].toInt() and 0x7F) shl 7) or
            (buf[offset + 3].toInt() and 0x7F)
    }

    private fun readBigEndianInt(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0xFF) shl 24) or
            ((buf[offset + 1].toInt() and 0xFF) shl 16) or
            ((buf[offset + 2].toInt() and 0xFF) shl 8) or
            (buf[offset + 3].toInt() and 0xFF)
    }

    private fun readFully(input: InputStream, buffer: ByteArray, count: Int): Boolean {
        var total = 0
        while (total < count) {
            val read = input.read(buffer, total, count - total)
            if (read <= 0) return false
            total += read
        }
        return true
    }

    private fun skipFully(input: InputStream, count: Long): Boolean {
        var remaining = count
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                if (input.read() < 0) return false
                remaining--
            }
        }
        return true
    }

    companion object {
        const val ROOT_ASSET_DIR = "mp3"
        private const val MAX_ARTWORK_BYTES = 5 * 1024 * 1024
    }
}
