package id.sigapri.prod

import com.google.gson.JsonParseException
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthErrors
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.BackendException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.IOException

/**
 * Jalankan permintaan lalu petakan galatnya: jaringan, 5xx, 408, 429, 401 (belum masuk / sesi berakhir), dan jawaban
 * yang bukan JSON (mis. portal Wi-Fi) → IOException (dicoba ulang, laporan menunggu di outbox); 4xx lain →
 * [BackendException] dengan `code` dan `msg` dari sigap-be.
 */
internal suspend fun <T> SigapBeClients.call(block: suspend () -> retrofit2.Response<T>): T {
    val response = try {
        block()
    } catch (e: JsonParseException) {
        throw IOException("Jawaban server tidak dikenali", e)
    }
    if (response.isSuccessful) return response.body() ?: throw IOException("Jawaban server kosong")
    val status = response.code()
    val error = runCatching { gson.fromJson(response.errorBody()?.string(), ApiError::class.java) }.getOrNull()
    val message = error?.msg ?: "HTTP $status"
    if (status >= 500 || status == 408 || status == 429 || status == 401) throw IOException("Server $status: $message")
    throw BackendException(error?.code ?: "http_$status", message)
}

/** Masuk / daftar lewat sigap-be. Sesi disimpan di [SessionStore] dan dipakai semua permintaan. */
class SigapBeAuth(
    private val clients: SigapBeClients,
    private val clock: () -> Long = { System.currentTimeMillis() / 1000 },
) : AuthBackend {
    private fun StoredSession.toSession() = AuthSession(userId, email)

    override val session: StateFlow<AuthSession?> = clients.sessions.session
        .map { it?.toSession() }
        .stateIn(CoroutineScope(SupervisorJob() + Dispatchers.Default), SharingStarted.Eagerly, clients.sessions.session.value?.toSession())

    override suspend fun signIn(email: String, password: String): AuthSession = start(email) {
        val response = clients.auth.signIn(SignInBody(email, password))
        // 401 di sini = email/kata sandi salah, bukan sesi berakhir.
        if (response.code() == 401) throw BackendException(AuthErrors.INVALID_CREDENTIALS, "Email atau kata sandi salah")
        response
    }

    override suspend fun signUp(name: String, email: String, password: String): AuthSession = try {
        start(email) { clients.auth.signUp(SignUpBody(name, email, password, password)) }
    } catch (e: BackendException) {
        throw if (e.code == "EMAIL_TAKEN") BackendException(AuthErrors.EMAIL_TAKEN, e.message.orEmpty()) else e
    }

    private suspend fun start(email: String, request: suspend () -> retrofit2.Response<Envelope<SessionDto>>): AuthSession {
        val stored = clients.call(request).data.toStored(email, clock())
        clients.sessions.save(stored)
        return stored.toSession()
    }

    /** Sesi lokal selalu dihapus; pencabutan token di server sebisanya (offline tetap bisa keluar). */
    override suspend fun signOut() {
        clients.sessions.session.value?.let { s -> runCatching { clients.api.logout(RefreshBody(s.refreshToken)).body()?.close() } }
        clients.sessions.save(null)
    }
}
