package id.sigapri.prod

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.Route
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/*
 * REST Supabase lewat Retrofit + Gson (MATERI_MTS.md S10 [T1]) menggantikan supabase-kt (Keputusan #31, X9).
 * - Auth (GoTrue) & respons Storage/galat memakai DTO Gson di bawah.
 * - Isi/hasil RPC PostgREST memakai kontrak data domain yang sudah ada (kotlinx.serialization `SigapJson`, snake_case,
 *   dipakai juga Room & fixture mock) dan dikirim sebagai RequestBody/ResponseBody mentah. [T2]
 * Tidak ada Realtime: data dimuat ulang saat layar dibuka / tarik-untuk-muat-ulang + WorkManager (Q-X2, 2026-12-13).
 */

/** PostgREST (RPC) dan Storage. */
interface SupabaseRestApi {
    /** `POST /rest/v1/rpc/{fungsi}` dengan argumen bernama (JSON objek). RPC `returns void` menjawab tanpa isi. */
    @POST("rest/v1/rpc/{function}")
    suspend fun rpc(@Path("function") function: String, @Body params: RequestBody): retrofit2.Response<ResponseBody>

    /** Unggah objek ke bucket privat; `x-upsert: false` → objek yang sudah ada ditolak (409 / Duplicate). */
    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun upload(
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) path: String,
        @Body body: RequestBody,
        @Header("x-upsert") upsert: String = "false",
    ): retrofit2.Response<StorageObject>
}

/** Supabase Auth (GoTrue): OTP telepon, konfirmasi kode, perpanjang sesi, keluar. */
interface SupabaseAuthApi {
    @POST("auth/v1/otp")
    suspend fun requestOtp(@Body body: OtpRequest): retrofit2.Response<ResponseBody>

    /** Konfirmasi kode OTP. Path = endpoint GoTrue (pihak ketiga, config/banned-words-allow.txt — Keputusan #16). */
    @POST("auth/v1/verify")
    suspend fun confirmOtp(@Body body: OtpConfirmRequest): retrofit2.Response<SessionDto>

    /** Dipanggil sinkron dari [TokenAuthenticator] (thread OkHttp), jadi bukan suspend. */
    @POST("auth/v1/token")
    fun refresh(@Body body: RefreshRequest, @Query("grant_type") grantType: String = "refresh_token"): Call<SessionDto>

    @POST("auth/v1/logout")
    suspend fun logout(): retrofit2.Response<ResponseBody>
}

// ---------------- DTO Gson ----------------

data class OtpRequest(val phone: String, val channel: String)

data class OtpConfirmRequest(val phone: String, val token: String, val type: String = "sms")

data class RefreshRequest(@SerializedName("refresh_token") val refreshToken: String)

data class SessionDto(
    @SerializedName("access_token") val accessToken: String?,
    @SerializedName("refresh_token") val refreshToken: String?,
    @SerializedName("expires_in") val expiresIn: Long?,
    val user: UserDto?,
)

data class UserDto(val id: String?, val phone: String?)

data class StorageObject(@SerializedName("Key") val key: String?)

/** Galat PostgREST: `code` = SQLSTATE (mis. P0001 dari RAISE di RPC), `message` = pesan server. */
data class PostgrestError(val code: String?, val message: String?)

/** Galat Storage: `statusCode` dikirim sebagai string ("409"), `error` mis. "Duplicate". */
data class StorageError(val statusCode: String?, val error: String?, val message: String?)

/** Galat GoTrue: bentuk lama (`error`, `error_description`) atau baru (`error_code`, `msg`). */
data class AuthError(
    val error: String?,
    @SerializedName("error_description") val errorDescription: String?,
    @SerializedName("error_code") val errorCode: String?,
    val msg: String?,
) {
    val text: String get() = msg ?: errorDescription ?: error ?: errorCode.orEmpty()
}

fun StoredSession(dto: SessionDto, fallbackPhone: String, nowEpochS: Long): StoredSession? {
    val access = dto.accessToken ?: return null
    return StoredSession(
        accessToken = access,
        refreshToken = dto.refreshToken.orEmpty(),
        expiresAt = nowEpochS + (dto.expiresIn ?: 3600L),
        userId = dto.user?.id.orEmpty(),
        phone = dto.user?.phone?.takeIf { it.isNotBlank() } ?: fallbackPhone,
    )
}

// ---------------- Klien ----------------

/** Klien Retrofit SIGAP untuk satu proyek Supabase. */
class SupabaseClients(val rest: SupabaseRestApi, val auth: SupabaseAuthApi, val sessions: SessionStore, val gson: Gson)

/**
 * Membuat klien Retrofit (S10): header `apikey` + `Authorization: Bearer` (token sesi, atau anon key untuk tamu),
 * perpanjang sesi otomatis saat 401, batas waktu OkHttp → IOException sehingga WorkManager yang mengatur backoff.
 */
fun createSupabaseClients(
    url: String,
    anonKey: String,
    sessions: SessionStore,
    clock: () -> Long = { System.currentTimeMillis() / 1000 },
): SupabaseClients {
    val gson = Gson()
    val base = url.trimEnd('/') + "/"
    // Klien tanpa Authenticator untuk perpanjang sesi (hindari rekursi 401 → refresh → 401).
    val plain = OkHttpClient.Builder()
        .addInterceptor(ApiKeyInterceptor(anonKey) { null })
        .timeouts()
        .build()
    val authApi = Retrofit.Builder().baseUrl(base).client(plain).addConverterFactory(GsonConverterFactory.create(gson)).build()
        .create(SupabaseAuthApi::class.java)
    val refresher = TokenAuthenticator(authApi, sessions, clock)
    val client = OkHttpClient.Builder()
        .addInterceptor(ApiKeyInterceptor(anonKey) { refresher.validToken() })
        .authenticator(refresher)
        .timeouts()
        .build()
    val retrofit = Retrofit.Builder().baseUrl(base).client(client).addConverterFactory(GsonConverterFactory.create(gson)).build()
    return SupabaseClients(retrofit.create(SupabaseRestApi::class.java), retrofit.create(SupabaseAuthApi::class.java), sessions, gson)
}

/** Batas tanpa kemajuan per percobaan; setelah itu diserahkan ke backoff WorkManager (CLAUDE.md » Offline-first). */
private fun OkHttpClient.Builder.timeouts() = connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)

/** Setiap permintaan: `apikey` + `Authorization` (token sesi bila masuk, selain itu anon key). */
private class ApiKeyInterceptor(private val anonKey: String, private val token: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("apikey", anonKey)
            .header("Authorization", "Bearer ${token() ?: anonKey}")
            .build()
        return chain.proceed(request)
    }
}

/**
 * Perpanjang sesi: sebelum permintaan bila token hampir habis ([validToken]) dan saat server menjawab 401
 * ([authenticate]). Refresh token ditolak → sesi dihapus (pengguna kembali sebagai tamu; laporan tetap di outbox).
 */
private class TokenAuthenticator(
    private val api: SupabaseAuthApi,
    private val sessions: SessionStore,
    private val clock: () -> Long,
) : Authenticator {

    fun validToken(): String? {
        val s = sessions.session.value ?: return null
        if (s.expiresAt - clock() > REFRESH_MARGIN_S) return s.accessToken
        return refresh(s)?.accessToken ?: sessions.session.value?.accessToken
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.priorResponse != null) return null // sudah dicoba sekali
        val s = sessions.session.value ?: return null
        val sent = response.request.header("Authorization")?.removePrefix("Bearer ")
        // Thread lain sudah memperpanjang: ulangi dengan token baru tanpa refresh lagi.
        val fresh = if (sent != s.accessToken) s else refresh(s) ?: return null
        return response.request.newBuilder().header("Authorization", "Bearer ${fresh.accessToken}").build()
    }

    @Synchronized
    private fun refresh(old: StoredSession): StoredSession? {
        val current = sessions.session.value ?: return null
        if (current.accessToken != old.accessToken) return current
        if (current.refreshToken.isBlank()) return null
        val result = runCatching { api.refresh(RefreshRequest(current.refreshToken)).execute() }.getOrNull() ?: return null
        if (result.code() in 400..499) { sessions.save(null); return null }
        val next = result.body()?.let { StoredSession(it, current.phone, clock()) } ?: return null
        sessions.save(next.copy(userId = next.userId.ifBlank { current.userId }))
        return sessions.session.value
    }

    private companion object { const val REFRESH_MARGIN_S = 60L }
}
