package id.sigapri.core.data.fake

import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.AuthErrors
import id.sigapri.core.data.remote.AuthRules
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.platform.NetworkSimulator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

/** Penyimpan sesi masuk (varian mock: SharedPreferences) agar tetap masuk setelah aplikasi ditutup. */
interface SessionStore {
    fun load(): AuthSession?
    fun save(session: AuthSession?)
}

/**
 * Masuk palsu (varian mock): kata sandi apa pun diterima kecuali [WRONG_PASSWORD], dan [TAKEN_EMAIL] selalu "sudah
 * terdaftar" saat mendaftar. Setiap panggilan melewati simulator jaringan.
 */
class FakeAuth(private val network: NetworkSimulator, private val store: SessionStore, private val ids: IdGenerator) : AuthBackend {
    private val state = MutableStateFlow(store.load())
    override val session: StateFlow<AuthSession?> = state.asStateFlow()

    private fun gate() {
        when (network.condition.value) {
            NetworkCondition.OFFLINE -> throw IOException("Tidak ada jaringan (simulator)")
            NetworkCondition.SERVER_DOWN -> throw IOException("Server tidak merespons (simulator)")
            else -> Unit
        }
    }

    override suspend fun signIn(email: String, password: String): AuthSession {
        gate()
        if (password == WRONG_PASSWORD || password.length < AuthRules.PASSWORD_MIN) {
            throw BackendException(AuthErrors.INVALID_CREDENTIALS, "Email atau kata sandi salah")
        }
        return start(email)
    }

    override suspend fun signUp(name: String, email: String, password: String): AuthSession {
        gate()
        if (email == TAKEN_EMAIL) throw BackendException(AuthErrors.EMAIL_TAKEN, "Email sudah terdaftar")
        return start(email)
    }

    private fun start(email: String) = AuthSession(state.value?.userId ?: ids.newId(), email).also {
        state.value = it
        store.save(it)
    }

    override suspend fun signOut() {
        state.value = null
        store.save(null)
    }

    companion object {
        const val WRONG_PASSWORD = "00000000"
        const val TAKEN_EMAIL = "terdaftar@contoh.id"
    }
}

