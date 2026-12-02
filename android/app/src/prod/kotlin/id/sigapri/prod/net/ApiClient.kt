package id.sigapri.prod.net

import java.io.IOException

/** Sumber token akses dan perpanjangan sesi (diimplementasikan `SessionManager`). */
interface TokenProvider {
    fun accessToken(): String?

    /**
     * Dipanggil setelah [rejected] ditolak 401. true bila token baru tersedia — diperpanjang sekarang atau oleh
     * permintaan lain yang bersamaan; false bila sesi berakhir dan pengguna harus masuk lagi.
     */
    suspend fun refresh(rejected: String): Boolean
}

/**
 * Permintaan berotorisasi untuk API per domain. Status dipetakan oleh [orThrow]; jawaban 401 membuat sesi diperpanjang
 * sekali (V3) lalu permintaan diulang, sehingga token akses 15 menit tidak pernah terasa oleh pengguna.
 */
class ApiClient(private val transport: HttpTransport, private val tokens: TokenProvider) {

    /** Wajib masuk. Belum masuk atau sesi berakhir → [IOException]: outbox menunggu sampai pengguna masuk lagi. */
    suspend fun signedIn(request: ApiRequest): ApiResponse {
        val token = tokens.accessToken() ?: throw IOException("Belum masuk")
        val response = transport.execute(request, token)
        if (response.status != UNAUTHORIZED || !tokens.refresh(token)) return response.orThrow()
        return transport.execute(request, tokens.accessToken()).orThrow()
    }

    /** Tamu boleh. Token ikut bila ada agar server mengisi keadaan pengguna (`viewer`, `viewer_participated`). */
    suspend fun guestAllowed(request: ApiRequest): ApiResponse {
        val token = tokens.accessToken() ?: return transport.execute(request).orThrow()
        val response = transport.execute(request, token)
        if (response.status != UNAUTHORIZED) return response.orThrow()
        // Sesi berakhir di tengah jalan: tetap tampilkan data publik sebagai tamu.
        return transport.execute(request, if (tokens.refresh(token)) tokens.accessToken() else null).orThrow()
    }

    private companion object {
        const val UNAUTHORIZED = 401
    }
}
