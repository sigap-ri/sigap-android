package id.sigapri.prod.api

import id.sigapri.core.data.remote.BackendException
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.asPathSegment
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.ByteArrayContent
import java.io.IOException
import java.util.Base64

/**
 * Klien tus 1.0 minimal untuk foto laporan (V22–V24):
 * 1. `POST /v1/uploads` membuat unggahan ber-id `photo_id` — idempoten, aman diulang.
 * 2. `HEAD` menanyakan berapa byte yang sudah diterima server.
 * 3. `PATCH` mengirim sisa file per potongan [chunkBytes].
 *
 * Sinyal putus di tengah tidak mengulang dari awal: percobaan berikutnya (backoff WorkManager) melanjutkan dari offset
 * server. Server memeriksa isi file dan membuang EXIF/GPS lagi; foto yang sudah selesai dianggap berhasil.
 */
class TusUploader(private val api: ApiClient, private val chunkBytes: Int = DEFAULT_CHUNK_BYTES) {

    suspend fun upload(reportId: String, photoId: String, position: Int, bytes: ByteArray, onProgress: suspend (Float) -> Unit) {
        val metadata = metadata("report_id" to reportId, "photo_id" to photoId, "position" to position.toString(), "content_type" to JPEG)
        api.signedIn(ApiRequest(HttpMethod.Post, "/v1/uploads", headers = TUS + mapOf("Upload-Length" to bytes.size.toString(), "Upload-Metadata" to metadata)))

        val path = "/v1/uploads/${photoId.asPathSegment()}"
        var offset = serverOffset(path)
        var mismatches = 0
        onProgress(offset.toFloat() / bytes.size)
        while (offset < bytes.size) {
            val end = minOf(offset + chunkBytes, bytes.size)
            val chunk = ByteArrayContent(bytes.copyOfRange(offset, end), OFFSET_OCTET_STREAM)
            offset = try {
                val response = api.signedIn(ApiRequest(HttpMethod.Patch, path, headers = TUS + ("Upload-Offset" to offset.toString()), body = chunk))
                response.headers[UPLOAD_OFFSET]?.toIntOrNull() ?: end
            } catch (e: BackendException) {
                // `offset_mismatch`: potongan sebelumnya ternyata sampai walau jawabannya hilang → ikuti posisi server.
                if (e.code != OFFSET_MISMATCH || ++mismatches > MAX_MISMATCHES) throw e
                serverOffset(path)
            }
            onProgress(offset.toFloat() / bytes.size)
        }
    }

    private suspend fun serverOffset(path: String): Int =
        api.signedIn(ApiRequest(HttpMethod.Head, path, headers = TUS)).headers[UPLOAD_OFFSET]?.toIntOrNull()
            ?: throw IOException("Server tidak mengirim Upload-Offset")

    /** `Upload-Metadata`: pasangan `kunci base64(nilai)` dipisah koma (tus 1.0). */
    private fun metadata(vararg pairs: Pair<String, String>): String =
        pairs.joinToString(",") { (key, value) -> "$key ${Base64.getEncoder().encodeToString(value.encodeToByteArray())}" }

    private companion object {
        /** 512 KB per PATCH: kemajuan terlihat di sinyal lemah, tetap sedikit permintaan untuk foto ±1–2 MB. */
        const val DEFAULT_CHUNK_BYTES = 512 * 1024
        const val MAX_MISMATCHES = 3
        const val OFFSET_MISMATCH = "offset_mismatch"
        const val UPLOAD_OFFSET = "Upload-Offset"
        const val JPEG = "image/jpeg"
        val TUS = mapOf("Tus-Resumable" to "1.0.0")
        val OFFSET_OCTET_STREAM = ContentType("application", "offset+octet-stream")
    }
}
