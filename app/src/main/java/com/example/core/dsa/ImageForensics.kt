package com.example.core.dsa

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Image forensics utility providing:
 * - SHA-256 cryptographic digest for O(1) exact duplicate detection
 * - 64-bit perceptual difference hash (dHash) + Hamming distance (bitCount)
 * - Full EXIF metadata extraction & GPS DMS-to-decimal conversion
 */
object ImageForensics {

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    /**
     * Computes a 64-bit horizontal gradient difference hash (dHash).
     * Scales bitmap to 9x8 and sets bit i if pixel(x, y) > pixel(x+1, y).
     * Time: O(W*H) downsample + O(64) hash bits. Space: O(1).
     */
    fun computeDHash(bitmap: Bitmap): Long {
        val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
        var hash = 0L
        var bitIndex = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = luminance(scaled.getPixel(x, y))
                val right = luminance(scaled.getPixel(x + 1, y))
                if (left > right) {
                    hash = hash or (1L shl bitIndex)
                }
                bitIndex++
            }
        }
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return hash
    }

    fun hammingDistance(h1: Long, h2: Long): Int = java.lang.Long.bitCount(h1 xor h2)

    fun similarityPercent(distance: Int): Int =
        (((64 - distance.coerceIn(0, 64)) / 64.0) * 100.0).roundToInt()

    fun formatDHashHex(hash: Long): String = String.format("%016x", hash)

    private fun luminance(pixel: Int): Double {
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        return 0.299 * r + 0.587 * g + 0.114 * b
    }

    data class AnalyzedImage(
        val sha256: String,
        val dHashValue: Long,
        val dHashHex: String,
        val exif: ExifMetadata,
        val byteSize: Int
    )

    fun analyzeUri(context: Context, uri: Uri): Result<AnalyzedImage> = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open image stream.")

        val sha = sha256Hex(bytes)
        val exif = extractExif(bytes)

        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: error("Could not decode image bitmap.")

        val dHash = computeDHash(bitmap)
        bitmap.recycle()

        AnalyzedImage(
            sha256 = sha,
            dHashValue = dHash,
            dHashHex = formatDHashHex(dHash),
            exif = exif,
            byteSize = bytes.size
        )
    }

    fun extractExif(bytes: ByteArray): ExifMetadata {
        return try {
            val exif = ExifInterface(ByteArrayInputStream(bytes))
            val make = exif.getAttribute(ExifInterface.TAG_MAKE).orEmpty().ifBlank { "N/A" }
            val model = exif.getAttribute(ExifInterface.TAG_MODEL).orEmpty().ifBlank { "N/A" }
            val dateTime = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                ?: "N/A"
            val exposure = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.let { "${it}s" } ?: "N/A"
            val fNum = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" } ?: "N/A"
            val iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS) ?: "N/A"
            val focal = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)?.let { "${it}mm" } ?: "N/A"
            val orientation = when (exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            )) {
                ExifInterface.ORIENTATION_NORMAL -> "Normal (0°)"
                ExifInterface.ORIENTATION_ROTATE_90 -> "Rotate 90°"
                ExifInterface.ORIENTATION_ROTATE_180 -> "Rotate 180°"
                ExifInterface.ORIENTATION_ROTATE_270 -> "Rotate 270°"
                else -> "N/A"
            }
            val flashVal = exif.getAttributeInt(ExifInterface.TAG_FLASH, -1)
            val flash = if (flashVal == -1) "N/A" else if ((flashVal and 1) == 1) "Fired" else "Off"

            val rawLat = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)
            val rawLatRef = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF)
            val rawLon = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)
            val rawLonRef = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF)

            val latDec = dmsToDecimal(rawLat, rawLatRef)
            val lonDec = dmsToDecimal(rawLon, rawLonRef)
            val altRaw = exif.getAltitude(Double.NaN)
            val alt = if (altRaw.isNaN()) null else altRaw

            val hasData = make != "N/A" || model != "N/A" || dateTime != "N/A" ||
                latDec != null || lonDec != null || exposure != "N/A"

            ExifMetadata(
                make = make,
                model = model,
                dateTime = dateTime,
                exposureTime = exposure,
                fNumber = fNum,
                iso = iso,
                focalLength = focal,
                orientation = orientation,
                flash = flash,
                gpsLatDms = if (rawLat != null) "$rawLat ${rawLatRef.orEmpty()}".trim() else null,
                gpsLonDms = if (rawLon != null) "$rawLon ${rawLonRef.orEmpty()}".trim() else null,
                latitude = latDec,
                longitude = lonDec,
                altitudeMeters = alt,
                hasExifData = hasData
            )
        } catch (_: Exception) {
            ExifMetadata(hasExifData = false)
        }
    }

    /**
     * Converts EXIF rational DMS format ("33/1,41/1,2456/100", "N") to signed decimal degrees.
     */
    fun dmsToDecimal(dms: String?, ref: String?): Double? {
        if (dms.isNullOrBlank()) return null
        val parts = dms.split(",").map { it.trim() }
        if (parts.size < 3) return null
        val deg = parseRational(parts[0]) ?: return null
        val min = parseRational(parts[1]) ?: return null
        val sec = parseRational(parts[2]) ?: return null
        var decimal = abs(deg) + (min / 60.0) + (sec / 3600.0)
        val normalizedRef = ref?.trim()?.uppercase().orEmpty()
        if (normalizedRef == "S" || normalizedRef == "W") {
            decimal = -decimal
        }
        return decimal
    }

    private fun parseRational(token: String): Double? {
        return if (token.contains("/")) {
            val pair = token.split("/")
            val num = pair.getOrNull(0)?.toDoubleOrNull() ?: return null
            val den = pair.getOrNull(1)?.toDoubleOrNull() ?: return null
            if (den == 0.0) null else num / den
        } else {
            token.toDoubleOrNull()
        }
    }
}
