package id.sigapri.prod

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.Route
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/*
 * REST sigap-be lewat Retrofit + Gson (MATERI_MTS.md S10 [T1]). Kontrak: sigap-be/openapi.yaml.
 * sigap-ai tidak pernah dipanggil aplikasi; hasilnya sampai lewat kejadian di sigap-be.
 */

/** Semua jawaban sukses berbentuk `{msg, data, meta?}`. */
data class Envelope<T>(val data: T)

data class Meta(@SerializedName("has_next") val hasNext: Boolean)
data class PageEnvelope<T>(val data: List<T>, val meta: Meta)

/** Jawaban galat `{msg, code}`. */
data class ApiError(val msg: String?, val code: String?)

interface SigapBeAuthApi {
    @POST("api/auth/signin") suspend fun signIn(@Body body: SignInBody): retrofit2.Response<Envelope<SessionDto>>
    @POST("api/auth/signup") suspend fun signUp(@Body body: SignUpBody): retrofit2.Response<Envelope<SessionDto>>

    /** Dipanggil sinkron dari [TokenAuthenticator] (thread OkHttp), jadi bukan suspend. */
    @POST("api/auth/refresh") fun refresh(@Body body: RefreshBody): Call<Envelope<SessionDto>>
}

interface SigapBeApi {
    @POST("api/auth/logout") suspend fun logout(@Body body: RefreshBody): retrofit2.Response<ResponseBody>

    @GET("api/me") suspend fun me(): retrofit2.Response<Envelope<MeDto>>
    @Multipart @PATCH("api/me") suspend fun updateMe(@Part nama: MultipartBody.Part): retrofit2.Response<ResponseBody>
    @GET("api/me/reports") suspend fun myReports(@Query("page") page: Int, @Query("limit") limit: Int): retrofit2.Response<PageEnvelope<MyReportDto>>
    @PUT("api/me/wilayah-pantauan") suspend fun setWilayah(@Body body: WilayahBody): retrofit2.Response<ResponseBody>
    @GET("api/wilayah/resolve") suspend fun resolveWilayah(@Query("lat") lat: Double, @Query("lng") lng: Double): retrofit2.Response<Envelope<WilayahDto>>

    /** [bbox] = minLng,minLat,maxLng,maxLat; [semua] ikut menyertakan yang belum terkonfirmasi & selesai ≤ 90 hari. */
    @GET("api/map/kejadian") suspend fun map(@Query("bbox") bbox: String, @Query("semua") semua: Boolean): retrofit2.Response<Envelope<MapDto>>
    @GET("api/kejadian/{id}") suspend fun kejadian(@Path("id") id: String): retrofit2.Response<Envelope<KejadianDto>>
    @PUT("api/kejadian/{id}/vote") suspend fun voteKejadian(@Path("id") id: String, @Body body: VoteBody): retrofit2.Response<ResponseBody>

    @GET("api/reports") suspend fun feed(@Query("limit") limit: Int): retrofit2.Response<PageEnvelope<ReportDto>>
    @GET("api/reports/{id}") suspend fun report(@Path("id") id: String): retrofit2.Response<Envelope<ReportDto>>
    @PUT("api/reports/{id}/vote") suspend fun voteReport(@Path("id") id: String, @Body body: VoteBody): retrofit2.Response<ResponseBody>
    @Multipart @POST("api/reports") suspend fun createReport(@Part parts: List<MultipartBody.Part>): retrofit2.Response<Envelope<CreatedReportDto>>
    @Multipart @POST("api/reports/{id}/media") suspend fun addMedia(@Path("id") id: String, @Part parts: List<MultipartBody.Part>): retrofit2.Response<ResponseBody>
    @DELETE("api/reports/{id}/media/{media_id}") suspend fun deleteMedia(@Path("id") id: String, @Path("media_id") mediaId: String): retrofit2.Response<ResponseBody>

    @GET("api/reports/{id}/comments") suspend fun comments(@Path("id") reportId: String, @Query("sort") sort: String, @Query("limit") limit: Int): retrofit2.Response<PageEnvelope<CommentDto>>
    @POST("api/reports/{id}/comments") suspend fun postComment(@Path("id") reportId: String, @Body body: CommentBody): retrofit2.Response<Envelope<CreatedCommentDto>>

    @GET("api/notifications") suspend fun notifications(@Query("limit") limit: Int): retrofit2.Response<PageEnvelope<NotificationDto>>
    @PATCH("api/notifications/{id}/read") suspend fun readNotification(@Path("id") id: String): retrofit2.Response<ResponseBody>
    @PATCH("api/notifications/read-all") suspend fun readAllNotifications(): retrofit2.Response<ResponseBody>
}

// ---------------- DTO Gson (waktu = string ISO 8601) ----------------

data class SignInBody(val email: String, val password: String)
data class SignUpBody(val nama: String, val email: String, val password: String, @SerializedName("confirm_password") val confirmPassword: String)
data class RefreshBody(@SerializedName("refresh_token") val refreshToken: String)
data class VoteBody(val value: Int)
data class CommentBody(val body: String, val anonim: Boolean)
data class WilayahBody(@SerializedName("wilayah_ids") val wilayahIds: List<Int>)

data class SessionDto(
    val token: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("expires_in") val expiresIn: Long,
    val user: UserDto?,
)

data class UserDto(@SerializedName("user_id") val userId: String?, val nama: String)
data class WilayahDto(@SerializedName("wilayah_id") val wilayahId: Int, val nama: String)

data class MeDto(
    val nama: String,
    val email: String,
    @SerializedName("wilayah_pantauan") val wilayahPantauan: List<WilayahDto>,
    @SerializedName("total_laporan") val totalLaporan: Int,
    @SerializedName("laporan_tergabung") val laporanTergabung: Int,
    @SerializedName("total_konfirmasi") val totalKonfirmasi: Int,
    @SerializedName("created_at") val createdAt: String,
)

data class MyKejadianDto(
    @SerializedName("kejadian_id") val kejadianId: String,
    val judul: String?,
    @SerializedName("jumlah_laporan") val jumlahLaporan: Int,
)

data class MyReportDto(
    @SerializedName("report_id") val reportId: String,
    val kategori: String,
    val deskripsi: String,
    val alamat: String?,
    val lat: Double,
    val lng: Double,
    @SerializedName("created_at") val createdAt: String,
    val kejadian: MyKejadianDto?,
)

data class MapDto(val features: List<FeatureDto>)
data class FeatureDto(val properties: KejadianDto)

data class KronologiDto(val waktu: String, val ringkasan: String, @SerializedName("report_ids") val reportIds: List<String>?)
data class MediaDto(@SerializedName("media_id") val mediaId: String, val url: String, @SerializedName("thumb_url") val thumbUrl: String?)

data class KejadianReportDto(
    @SerializedName("report_id") val reportId: String,
    val deskripsi: String,
    @SerializedName("comment_count") val commentCount: Int,
    val user: UserDto,
    val media: List<MediaDto>,
    @SerializedName("created_at") val createdAt: String,
)

/** Kejadian di peta; [kronologi] & [laporan] hanya ada di detail. */
data class KejadianDto(
    @SerializedName("kejadian_id") val kejadianId: String,
    val judul: String?,
    val kategori: String,
    val status: String,
    val lat: Double,
    val lng: Double,
    @SerializedName("is_marker") val isMarker: Boolean,
    @SerializedName("jumlah_laporan") val jumlahLaporan: Int,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String,
    @SerializedName("berakhir_at") val berakhirAt: String,
    @SerializedName("selesai_at") val selesaiAt: String?,
    val alamat: String?,
    val wilayah: WilayahDto,
    @SerializedName("laporan_terakhir_at") val laporanTerakhirAt: String,
    @SerializedName("comment_count") val commentCount: Int,
    @SerializedName("media_count") val mediaCount: Int,
    /** Foto pertama; null bila tanpa foto atau server belum mengirimnya. */
    @SerializedName("thumb_url") val thumbUrl: String?,
    @SerializedName("konfirmasi_count") val konfirmasiCount: Int,
    @SerializedName("my_vote") val myVote: Int,
    val kronologi: List<KronologiDto>?,
    val laporan: List<KejadianReportDto>?,
)

data class ReportKejadianDto(@SerializedName("kejadian_id") val kejadianId: String)

data class ReportDto(
    @SerializedName("report_id") val reportId: String,
    val kategori: String,
    val deskripsi: String,
    val alamat: String?,
    val lat: Double,
    val lng: Double,
    val wilayah: WilayahDto,
    @SerializedName("media_count") val mediaCount: Int,
    /** Foto pertama; null bila tanpa foto atau server belum mengirimnya. */
    @SerializedName("thumb_url") val thumbUrl: String?,
    @SerializedName("benar_count") val benarCount: Int,
    @SerializedName("my_vote") val myVote: Int,
    @SerializedName("comment_count") val commentCount: Int,
    val kejadian: ReportKejadianDto?,
    val user: UserDto,
    @SerializedName("created_at") val createdAt: String,
    /** Hanya ada di detail laporan. */
    val media: List<MediaDto>?,
)

data class CreatedReportDto(@SerializedName("report_id") val reportId: String, @SerializedName("created_at") val createdAt: String)
data class CreatedCommentDto(@SerializedName("comment_id") val commentId: String)

data class CommentDto(
    @SerializedName("comment_id") val commentId: String,
    val body: String,
    val user: UserDto,
    @SerializedName("created_at") val createdAt: String,
)

data class NotificationDto(
    @SerializedName("notif_id") val notifId: String,
    val tipe: String,
    val judul: String,
    @SerializedName("report_id") val reportId: String?,
    @SerializedName("kejadian_id") val kejadianId: String?,
    @SerializedName("is_read") val isRead: Boolean,
    @SerializedName("created_at") val createdAt: String,
)

fun SessionDto.toStored(email: String, nowEpochS: Long, fallbackUserId: String = "") =
    StoredSession(token, refreshToken, nowEpochS + expiresIn, user?.userId ?: fallbackUserId, email)

// ---------------- Klien ----------------

class SigapBeClients(val api: SigapBeApi, val auth: SigapBeAuthApi, val sessions: SessionStore, val gson: Gson)

/**
 * Klien Retrofit (S10): `Authorization: Bearer` dari sesi, perpanjang otomatis (juga saat 401), batas waktu OkHttp →
 * IOException sehingga WorkManager yang mengatur backoff.
 */
fun createSigapBeClients(url: String, sessions: SessionStore, clock: () -> Long = { System.currentTimeMillis() / 1000 }): SigapBeClients {
    val gson = Gson()
    fun retrofit(client: OkHttpClient) =
        Retrofit.Builder().baseUrl(url.trimEnd('/') + "/").client(client).addConverterFactory(GsonConverterFactory.create(gson)).build()
    // Tanpa Authenticator untuk masuk & perpanjang sesi (hindari rekursi 401 → refresh → 401).
    val auth = retrofit(OkHttpClient.Builder().timeouts().build()).create(SigapBeAuthApi::class.java)
    val refresher = TokenAuthenticator(auth, sessions, clock)
    val client = OkHttpClient.Builder().addInterceptor(BearerInterceptor(refresher::validToken)).authenticator(refresher).timeouts().build()
    return SigapBeClients(retrofit(client).create(SigapBeApi::class.java), auth, sessions, gson)
}

/** Batas tanpa kemajuan per percobaan; setelah itu diserahkan ke backoff WorkManager (CLAUDE.md » Offline-first). */
private fun OkHttpClient.Builder.timeouts() = connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)

private class BearerInterceptor(private val token: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val t = token() ?: return chain.proceed(chain.request())
        return chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $t").build())
    }
}

/**
 * Perpanjang sesi: sebelum permintaan bila token hampir habis ([validToken]) dan saat server menjawab 401
 * ([authenticate]). Refresh token sekali pakai, jadi [refresh] satu per satu. Ditolak → sesi dihapus (pengguna diminta
 * masuk lagi; laporan tetap di outbox).
 */
private class TokenAuthenticator(
    private val api: SigapBeAuthApi,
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
        val result = runCatching { api.refresh(RefreshBody(current.refreshToken)).execute() }.getOrNull() ?: return null
        // Hanya 401 yang berarti sesi berakhir; 429/5xx bersifat sementara dan tidak boleh mengeluarkan pengguna.
        if (result.code() == 401) { sessions.save(null); return null }
        val next = result.body()?.data?.toStored(current.email, clock(), current.userId) ?: return null
        sessions.save(next)
        return next
    }

    private companion object { const val REFRESH_MARGIN_S = 60L }
}
