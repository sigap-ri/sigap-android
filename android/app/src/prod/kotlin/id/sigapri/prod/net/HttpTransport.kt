package id.sigapri.prod.net

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import java.io.IOException

/**
 * Pengirim HTTP mentah ke backend NestJS: alamat dasar, timeout, dan header `Authorization` bila diberi token.
 * Tidak memetakan status (lihat [orThrow]) dan tidak mengurus sesi (lihat [ApiClient]).
 *
 * Alamat kosong (build rilis tanpa `sigap.api.url`) → setiap permintaan gagal sebagai [IOException]: aplikasi berjalan
 * seperti offline dan outbox tetap menyimpan laporan.
 */
class HttpTransport(baseUrl: String, engine: HttpClientEngine) {
    private val base = baseUrl.trim().trimEnd('/')

    private val http = HttpClient(engine) {
        expectSuccess = false
        // Server tidak pernah mengalihkan; mengikuti pengalihan berisiko membawa token ke host lain.
        followRedirects = false
        install(HttpTimeout) {
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            socketTimeoutMillis = SOCKET_TIMEOUT_MS
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
        }
    }

    val isConfigured: Boolean get() = base.isNotEmpty()

    /** Alamat lengkap [path] (juga dipakai pemuat foto). */
    fun url(path: String): String = base + path

    /** Kirim [request]; mengembalikan jawaban berstatus apa pun. Gagal jaringan/timeout → [IOException]. */
    suspend fun execute(request: ApiRequest, bearer: String? = null): ApiResponse {
        if (!isConfigured) throw IOException("Alamat backend belum diatur (sigap.api.url di local.properties)")
        try {
            val response = http.request(url(request.path)) {
                method = request.method
                request.query.forEach { (key, value) -> parameter(key, value) }
                if (bearer != null) bearerAuth(bearer)
                request.headers.forEach { (key, value) -> header(key, value) }
                request.body?.let { setBody(it) }
            }
            return ApiResponse(response.status.value, response.headers, response.bodyAsText())
        } catch (e: HttpRequestTimeoutException) {
            throw IOException(e.message, e)
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000L
        const val SOCKET_TIMEOUT_MS = 30_000L

        /** Satu permintaan termasuk potongan foto 512 KB di sinyal lemah. */
        const val REQUEST_TIMEOUT_MS = 60_000L
    }
}
