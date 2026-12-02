package id.sigapri.core.data.fake

import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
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
 * Masuk OTP palsu (varian mock, onboarding.jsx `LoginOtp`): kode apa pun diterima kecuali [WRONG_CODE] ("Ketik 000000
 * untuk melihat kondisi kode salah"). Setiap panggilan melewati simulator jaringan.
 */
class FakeAuth(private val network: NetworkSimulator, private val store: SessionStore, private val ids: IdGenerator) : AuthBackend {
    private val state = MutableStateFlow(store.load())
    override val session: StateFlow<AuthSession?> = state.asStateFlow()

    /** Kode OTP yang dikirim terakhir per nomor (uji). */
    val requested: MutableList<Pair<String, OtpChannel>> = mutableListOf()

    private fun gate() {
        when (network.condition.value) {
            NetworkCondition.OFFLINE -> throw IOException("Tidak ada jaringan (simulator)")
            NetworkCondition.SERVER_DOWN -> throw IOException("Server tidak merespons (simulator)")
            else -> Unit
        }
    }

    override suspend fun requestOtp(phone: String, channel: OtpChannel) {
        gate()
        requested += phone to channel
    }

    override suspend fun confirmOtp(phone: String, code: String): AuthSession {
        gate()
        if (code == WRONG_CODE || code.length != CODE_LENGTH) throw BackendException("otp_invalid", "Kode salah")
        return AuthSession(state.value?.userId ?: ids.newId(), phone).also {
            state.value = it
            store.save(it)
        }
    }

    override suspend fun signOut() {
        state.value = null
        store.save(null)
    }

    override suspend fun deleteAccount() {
        gate()
        if (state.value == null) throw BackendException("unauthenticated", "Masuk dulu dengan nomor HP")
        signOut()
    }

    companion object {
        const val WRONG_CODE = "000000"
        const val CODE_LENGTH = 6
    }
}

