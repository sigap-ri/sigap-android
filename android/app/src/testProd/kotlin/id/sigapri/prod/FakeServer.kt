package id.sigapri.prod

import id.sigapri.prod.auth.SessionManager
import id.sigapri.prod.auth.StoredSession
import id.sigapri.prod.auth.TokenStore
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.HttpTransport
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Collections

/** Satu permintaan yang diterima server tiruan. */
class Call(val method: HttpMethod, val path: String, val query: Parameters, val headers: Headers, val contentType: ContentType?, val body: ByteArray) {
    val text: String get() = body.decodeToString()
    val json: JsonObject get() = Json.parseToJsonElement(text).jsonObject
    val bearer: String? get() = headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
}

/**
 * Backend tiruan untuk uji klien REST varian prod: mencatat setiap permintaan ([calls]) dan menjawab lewat [handler].
 * Susunan objek sama dengan `ProdModule` (transport → sesi → ApiClient).
 */
class FakeServer(session: StoredSession? = SIGNED_IN) {
    val calls: MutableList<Call> = Collections.synchronizedList(mutableListOf())
    var handler: suspend MockRequestHandleScope.(Call) -> HttpResponseData = { call -> throw AssertionError("Permintaan tak terduga: ${call.method.value} ${call.path}") }

    val engine = MockEngine { request ->
        val call = Call(request.method, request.url.encodedPath, request.url.parameters, request.headers, request.body.contentType, request.body.toByteArray())
        calls += call
        handler(call)
    }
    val store = MemoryTokenStore(session)
    val transport = HttpTransport(BASE_URL, engine)
    val sessions = SessionManager(transport, store)
    val api = ApiClient(transport, sessions)

    fun last(path: String): Call = synchronized(calls) { calls.last { it.path == path } }

    companion object {
        const val BASE_URL = "https://api.sigap.uji"
        val SIGNED_IN = StoredSession("user-1", "+6281234567890", "access-1", "refresh-1")
    }
}

class MemoryTokenStore(var stored: StoredSession?) : TokenStore {
    override fun load(): StoredSession? = stored
    override fun save(session: StoredSession?) {
        stored = session
    }
}

fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK): HttpResponseData =
    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

/** Jawaban error kontrak `{code, message}`. */
fun MockRequestHandleScope.apiError(status: Int, code: String, message: String = code): HttpResponseData =
    json("""{"code":"$code","message":"$message"}""", HttpStatusCode.fromValue(status))

fun MockRequestHandleScope.noContent(headers: Headers = Headers.Empty): HttpResponseData = respond("", HttpStatusCode.NoContent, headers)

fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.content

suspend inline fun <reified E : Throwable> assertThrows(block: suspend () -> Unit): E {
    try {
        block()
    } catch (e: Throwable) {
        if (e is E) return e
        throw AssertionError("Diharapkan ${E::class.simpleName}, didapat ${e::class.qualifiedName}: ${e.message}", e)
    }
    throw AssertionError("Diharapkan ${E::class.simpleName}, tidak ada exception")
}

/** tus: unggahan dibuat (atau sudah ada). */
fun MockRequestHandleScope.created(): HttpResponseData = respond("", HttpStatusCode.Created)
