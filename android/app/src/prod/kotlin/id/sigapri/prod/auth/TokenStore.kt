package id.sigapri.prod.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import id.sigapri.core.model.SigapJson
import kotlinx.serialization.Serializable
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Sesi tersimpan di HP: akun yang masuk + pasangan token (V2, diperbarui setiap V3). */
@Serializable
data class StoredSession(val userId: String, val phone: String, val accessToken: String, val refreshToken: String)

/** Penyimpan sesi. Penulisan wajib tuntas sebelum kembali: refresh token lama yang terpakai lagi mencabut seluruh sesi. */
interface TokenStore {
    fun load(): StoredSession?
    fun save(session: StoredSession?)
}

/** Enkripsi isi penyimpanan sesi (Android Keystore di HP; tiruan di uji JVM). */
interface TokenCipher {
    fun encrypt(plain: ByteArray): ByteArray
    fun decrypt(sealed: ByteArray): ByteArray
}

/**
 * Sesi di SharedPreferences privat, dienkripsi dengan kunci Android Keystore (tinjauan teknis A10): salinan file
 * preferensi tidak bisa dibaca tanpa kunci yang tidak pernah meninggalkan perangkat. Isi rusak atau kunci hilang
 * (mis. setelah dipulihkan ke HP lain) → dianggap keluar, pengguna masuk lagi dengan OTP.
 */
class EncryptedTokenStore(context: Context, private val cipher: TokenCipher = KeystoreTokenCipher()) : TokenStore {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun load(): StoredSession? {
        val sealed = prefs.getString(KEY, null) ?: return null
        return runCatching {
            val plain = cipher.decrypt(Base64.decode(sealed, Base64.NO_WRAP)).decodeToString()
            SigapJson.decodeFromString(StoredSession.serializer(), plain)
        }.onFailure { prefs.edit(commit = true) { remove(KEY) } }.getOrNull()
    }

    override fun save(session: StoredSession?) {
        val sealed = session?.let {
            val plain = SigapJson.encodeToString(StoredSession.serializer(), it).encodeToByteArray()
            Base64.encodeToString(cipher.encrypt(plain), Base64.NO_WRAP)
        }
        prefs.edit(commit = true) { if (sealed == null) remove(KEY) else putString(KEY, sealed) }
    }

    private companion object {
        const val FILE = "sigap_session"
        const val KEY = "session"
    }
}

/** AES-256-GCM dengan kunci yang dibuat dan disimpan di Android Keystore. Hasil = IV 12 byte + ciphertext + tag. */
class KeystoreTokenCipher(private val alias: String = "sigap_session_key") : TokenCipher {

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_BITS)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply { init(spec) }.generateKey()
    }

    override fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        return cipher.iv + cipher.doFinal(plain)
    }

    override fun decrypt(sealed: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, sealed, 0, IV_BYTES)) }
        return cipher.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES)
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_BITS = 256
        const val TAG_BITS = 128
        const val IV_BYTES = 12
    }
}
