package id.sigapri.prod

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Sesi sigap-be (access token + refresh token sekali pakai). [expiresAt] = epoch detik. */
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long,
    val userId: String,
    val email: String,
)

/**
 * Tempat sesi masuk. Prod: SharedPreferences privat aplikasi (S9 [T1]) agar tetap masuk setelah aplikasi ditutup;
 * uji JVM memakai [InMemorySessionStore].
 */
interface SessionStore {
    val session: StateFlow<StoredSession?>
    fun save(session: StoredSession?)
}

class InMemorySessionStore(initial: StoredSession? = null) : SessionStore {
    private val state = MutableStateFlow(initial)
    override val session: StateFlow<StoredSession?> = state.asStateFlow()
    override fun save(session: StoredSession?) { state.value = session }
}

class PrefsSessionStore(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    override val session: StateFlow<StoredSession?> = state.asStateFlow()

    private fun read(): StoredSession? {
        val access = prefs.getString(KEY_ACCESS, null) ?: return null
        return StoredSession(
            accessToken = access,
            refreshToken = prefs.getString(KEY_REFRESH, null).orEmpty(),
            expiresAt = prefs.getLong(KEY_EXPIRES, 0L),
            userId = prefs.getString(KEY_USER, null).orEmpty(),
            email = prefs.getString(KEY_EMAIL, null).orEmpty(),
        )
    }

    override fun save(session: StoredSession?) {
        prefs.edit().apply {
            if (session == null) {
                clear()
            } else {
                putString(KEY_ACCESS, session.accessToken)
                putString(KEY_REFRESH, session.refreshToken)
                putLong(KEY_EXPIRES, session.expiresAt)
                putString(KEY_USER, session.userId)
                putString(KEY_EMAIL, session.email)
            }
        }.apply()
        state.value = session
    }

    private companion object {
        const val PREFS = "sigap_be_auth"
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_EXPIRES = "expires_at"
        const val KEY_USER = "user_id"
        const val KEY_EMAIL = "email"
    }
}
