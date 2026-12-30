package id.sigapri.core.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import kotlin.math.max

/**
 * Menyiapkan foto laporan sebelum disimpan ke outbox (CLAUDE.md: "EXIF foto dihapus di HP sebelum upload").
 * Foto di-decode, diputar sesuai orientasi EXIF, diperkecil ke sisi terpanjang [maxEdgePx], lalu di-encode ulang
 * sebagai JPEG [quality] (1600 px supaya hasilnya di bawah batas 2 MB sigap-be). Encoding ulang membuang SELURUH metadata EXIF (GPS, merek/model, waktu).
 */
class PhotoProcessor(private val maxEdgePx: Int = 1600, private val quality: Int = 80) {

    /** Memproses [input] ke [output]; mengembalikan ukuran byte hasil. */
    fun process(input: File, output: File): Long {
        val orientation = runCatching {
            ExifInterface(input.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(input.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Bukan gambar: ${input.name}")
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdgePx) sample *= 2
        val decoded = BitmapFactory.decodeFile(input.path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw IOException("Gagal membaca gambar: ${input.name}")

        val scale = minOf(1f, maxEdgePx.toFloat() / max(decoded.width, decoded.height))
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            }
        }
        val prepared = if (matrix.isIdentity) {
            decoded
        } else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        }
        output.parentFile?.mkdirs()
        output.outputStream().use { out ->
            if (!prepared.compress(Bitmap.CompressFormat.JPEG, quality, out)) throw IOException("Gagal menyimpan foto")
        }
        if (prepared !== decoded) prepared.recycle()
        decoded.recycle()
        return output.length()
    }

    companion object {
        /** Tag EXIF yang tidak boleh ikut terunggah. */
        val SensitiveTags: List<String> = listOf(
            ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_GPS_LONGITUDE, ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_TIMESTAMP, ExifInterface.TAG_GPS_DATESTAMP, ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL,
            ExifInterface.TAG_DATETIME, ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_SOFTWARE,
            ExifInterface.TAG_CAMERA_OWNER_NAME, ExifInterface.TAG_BODY_SERIAL_NUMBER,
        )

        /** True bila [file] masih membawa salah satu [SensitiveTags] (diperiksa ulang sebelum unggah). */
        fun hasSensitiveExif(file: File): Boolean = runCatching {
            val exif = ExifInterface(file.path)
            SensitiveTags.any { !exif.getAttribute(it).isNullOrBlank() }
        }.getOrDefault(false)
    }
}
