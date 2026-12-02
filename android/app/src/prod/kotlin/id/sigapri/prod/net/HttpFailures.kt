package id.sigapri.prod.net

import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.model.SigapJson
import kotlinx.serialization.Serializable
import java.io.IOException

/**
 * Status HTTP → exception. Satu-satunya tempat aturan ini (docs/api.md §1, kontrak `Backend.kt`):
 *  - 401, 408, 429, 5xx → [IOException]: dicoba ulang dengan backoff. Termasuk sesi berakhir: laporan menunggu di outbox
 *    sampai pengguna masuk lagi ("Kirim Laporan" tidak pernah gagal permanen karena jaringan/sesi).
 *  - 4xx lain → [BackendException] dengan `code` + `message` dari body `{code, message}`: ditolak permanen.
 */
object HttpFailures {
    fun isRetryable(status: Int): Boolean = status == 401 || status == 408 || status == 429 || status >= 500

    fun of(response: ApiResponse): Exception {
        val error = parse(response.body)
        if (isRetryable(response.status)) return IOException("HTTP ${response.status}" + error?.let { " ${it.code}" }.orEmpty())
        return BackendException(error?.code ?: "http_${response.status}", error?.message ?: "Permintaan ditolak (HTTP ${response.status})")
    }

    /** Body bukan JSON error (mis. halaman proxy) → null. */
    private fun parse(body: String): ErrorBody? =
        if (body.isBlank()) null else runCatching { SigapJson.decodeFromString(ErrorBody.serializer(), body) }.getOrNull()

    @Serializable
    private data class ErrorBody(val code: String, val message: String = "")
}

/** Jawaban 2xx diteruskan; selain itu dilempar sesuai [HttpFailures]. */
fun ApiResponse.orThrow(): ApiResponse = if (isSuccess) this else throw HttpFailures.of(this)
