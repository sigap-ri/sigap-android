package id.sigapri.feature.onboarding

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.StyleSpan
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.designsystem.view.PhoneFieldView
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/**
 * Masuk dengan nomor HP (onboarding.jsx `LoginPhone`; padanan `LoginPhoneScreen`). [EXTRA_NEXT] = tujuan setelah masuk
 * (onboarding / lapor / kembali). Layar kode dibuka dengan Activity Result API (S3 [T2]); berhasil → Login ikut selesai.
 */
@AndroidEntryPoint
class LoginActivity : AppCompatActivity() {
    private val vm: LoginViewModel by viewModels()
    private val next get() = intent.getStringExtra(EXTRA_NEXT) ?: Screens.LOGIN_NEXT_BACK

    private val otp = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        findViewById<View>(R.id.login_root).padSystemBars(ime = true)
        val phone = findViewById<PhoneFieldView>(R.id.login_phone)
        phone.setHelper(getString(R.string.login_helper))
        phone.doAfterDigitsChanged(vm::updateDigits)
        val send = findViewById<View>(R.id.login_send)
        send.setOnClickListener { vm.send() }
        // Tombol "Kirim" di keyboard = "Kirim kode". Keyboard mengambang tidak memberi inset IME, jadi tombol di
        // bawah layar bisa tertutup keyboard (temuan galeri 2026-12-17); aksi IME tetap bisa mengirim.
        phone.editText.imeOptions = EditorInfo.IME_ACTION_SEND
        phone.editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_SEND) return@setOnEditorActionListener false
            if (send.isEnabled) vm.send()
            true
        }
        findViewById<View>(R.id.login_guest).setOnClickListener { guest() }
        findViewById<TextView>(R.id.login_agree).apply {
            text = agreeText()
            movementMethod = LinkMovementMethod.getInstance()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(vm.digitsFlow, vm.sendingFlow, vm.errorFlow) { d, s, e -> Triple(d, s, e) }.collect { (d, sending, err) ->
                        send.isEnabled = !sending && d.trimStart('0').length >= MIN_PHONE_DIGITS
                        phone.setError(err?.let(::getString))
                    }
                }
                launch { vm.sent.collect { p -> otp.launch(OtpActivity.intent(this@LoginActivity, p, next)) } }
            }
        }
    }

    /** "Lihat peta tanpa masuk": onboarding → izin lokasi; lainnya → kembali. */
    private fun guest() {
        if (next == Screens.LOGIN_NEXT_ONBOARDING) startActivity(Screens.permission(this, PermissionKind.Location, step = 1, onboarding = true))
        finish()
    }

    private fun agreeText(): CharSequence {
        val brand = sigapColor(DsR.color.sigap_brand_800)
        fun link(text: String, onClick: () -> Unit) = SpannableStringBuilder(text).apply {
            setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) = onClick()
                override fun updateDrawState(ds: android.text.TextPaint) { ds.color = brand; ds.isUnderlineText = true }
            }, 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return SpannableStringBuilder()
            .append(getString(R.string.login_agree_lead) + " ")
            .append(link(getString(R.string.login_terms_link)) { startActivity(Screens.rules(this)) })
            .append(" " + getString(R.string.login_agree_and) + " ")
            .append(link(getString(R.string.login_privacy_link)) { startActivity(Screens.privacyPolicy(this)) })
            .append(".")
    }

    companion object {
        const val EXTRA_NEXT = "next"
        fun intent(context: Context, next: String): Intent = Intent(context, LoginActivity::class.java).putExtra(EXTRA_NEXT, next)
    }
}
