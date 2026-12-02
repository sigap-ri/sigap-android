package id.sigapri.prod.net

import id.sigapri.core.model.SigapJson
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpMethod
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.KSerializer

/** Satu permintaan ke backend. [path] diawali `/v1/…`; nilai [query] di-encode otomatis. */
class ApiRequest(
    val method: HttpMethod,
    val path: String,
    val query: List<Pair<String, String>> = emptyList(),
    val body: OutgoingContent? = null,
    val headers: Map<String, String> = emptyMap(),
)

/** Jawaban mentah (semua status). [body] kosong untuk 204 dan HEAD. */
class ApiResponse(val status: Int, val headers: Headers, val body: String) {
    val isSuccess: Boolean get() = status in 200..299
}

/** Body JSON snake_case (`SigapJson`) — bentuknya harus sama persis dengan skema di openapi.yaml (repo SIGAPRI_BE). */
fun <T> jsonBody(serializer: KSerializer<T>, value: T): OutgoingContent =
    TextContent(SigapJson.encodeToString(serializer, value), ContentType.Application.Json)

fun <T> ApiResponse.decode(serializer: KSerializer<T>): T = SigapJson.decodeFromString(serializer, body)

/** Id di path (`/v1/incidents/{id}`) selalu di-encode, walau id dari server berupa UUID. */
fun String.asPathSegment(): String = encodeURLPathPart()

/** Angka koordinat tanpa notasi ilmiah (`1.0E-4`) untuk query string. */
fun Double.asQueryValue(): String = toBigDecimal().toPlainString()
