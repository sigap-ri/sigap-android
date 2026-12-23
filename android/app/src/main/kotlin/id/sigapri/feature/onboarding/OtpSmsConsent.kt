package id.sigapri.feature.onboarding

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

/**
 * [T3] OTP terisi otomatis dari SMS lewat **SMS User Consent API** (Keputusan #36).
 *
 * - Tanpa izin READ_SMS/RECEIVE_SMS dan tanpa hash aplikasi di isi SMS: Android menampilkan dialog sistem
 *   "Izinkan SIGAP RI membaca pesan ini?" untuk SATU SMS berisi kode; pengguna yang memutuskan.
 * - Hanya mendengarkan selama layar OTP terlihat (onStart–onStop) dan berhenti sendiri setelah 5 menit (batas API).
 * - Kode diambil dengan pola 6 digit pertama; isi SMS tidak disimpan atau dikirim ke mana pun.
 * - Gagal/ditolak/tanpa Google Play services → diam; pengguna tetap bisa mengetik kode manual.
 *
 * Uji di emulator: buka layar OTP, lalu `adb emu sms send 6282100000000 "Kode SIGAP RI kamu 123456"`.
 */
class OtpSmsConsent(private val activity: ComponentActivity, private val onCode: (String) -> Unit) : DefaultLifecycleObserver {

    private val consent = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE)?.let(::extractCode)?.let(onCode)
        }
        // Dengarkan lagi untuk SMS berikutnya (mis. setelah "Kirim ulang").
        start()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != SmsRetriever.SMS_RETRIEVED_ACTION) return
            val status = IntentCompat.getParcelableExtra(intent, SmsRetriever.EXTRA_STATUS, Status::class.java) ?: return
            if (status.statusCode != CommonStatusCodes.SUCCESS) return
            val ask = IntentCompat.getParcelableExtra(intent, SmsRetriever.EXTRA_CONSENT_INTENT, Intent::class.java) ?: return
            runCatching { consent.launch(ask) }
        }
    }
    private var registered = false

    init { activity.lifecycle.addObserver(this) }

    override fun onStart(owner: LifecycleOwner) {
        if (!registered) {
            // Siaran dikirim Google Play services dengan izin SEND_PERMISSION → aman diekspor.
            ContextCompat.registerReceiver(
                activity, receiver, IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION),
                SmsRetriever.SEND_PERMISSION, null, ContextCompat.RECEIVER_EXPORTED,
            )
            registered = true
        }
        start()
    }

    override fun onStop(owner: LifecycleOwner) {
        if (registered) {
            runCatching { activity.unregisterReceiver(receiver) }
            registered = false
        }
    }

    private fun start() {
        // Pengirim tidak dibatasi (null): nomor pengirim OTP berbeda per penyedia SMS.
        runCatching { SmsRetriever.getClient(activity).startSmsUserConsent(null) }
    }

    companion object {
        private val CODE = Regex("""(?<!\d)(\d{6})(?!\d)""")

        /** 6 digit pertama yang berdiri sendiri di isi SMS; null bila tidak ada. */
        fun extractCode(message: String): String? = CODE.find(message)?.groupValues?.get(1)
    }
}
