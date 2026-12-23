package id.sigapri.feature.onboarding

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.designsystem.view.OtpInputView
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Masukkan kode 6 digit (onboarding.jsx `LoginOtp`; padanan `LoginOtpScreen`). Berhasil → tujuan [LoginActivity.EXTRA_NEXT]:
 * onboarding → izin lokasi; lapor → Form Lapor; lainnya → kembali (RESULT_OK menutup layar Masuk juga).
 */
@AndroidEntryPoint
class OtpActivity : AppCompatActivity() {
    @Inject lateinit var flavor: FlavorNavigation
    private val vm: OtpViewModel by viewModels()
    private lateinit var input: OtpInputView

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp)
        findViewById<View>(R.id.otp_root).padSystemBars(ime = true)
        findViewById<MaterialToolbar>(R.id.otp_toolbar).setSigapNavigation { finish() }
        findViewById<View>(R.id.otp_change).setOnClickListener { finish() }
        findViewById<TextView>(R.id.otp_body).text = SpannableStringBuilder(getString(R.string.otp_body_lead) + " ").apply {
            val start = length
            // Spasi tak terputus: nomor tidak terbelah di antara "+62" dan sisanya.
            append(formatPhone(vm.phone.removePrefix("+62")).replace(' ', ' '))
            setSpan(StyleSpan(Typeface.BOLD), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(sigapColor(DsR.color.sigap_ink_1)), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            append(".")
        }
        input = findViewById(R.id.otp_input)
        input.editText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) { vm.updateCode(s?.toString().orEmpty()) }
        })
        input.onComplete = { vm.confirm() }
        input.focusInput()
        // Keputusan #36: kode dari SMS diisi otomatis setelah pengguna menyetujui dialog sistem (lalu langsung dikirim
        // lewat onComplete, sama seperti mengetik 6 digit).
        OtpSmsConsent(this) { code -> if (input.isEnabled) input.text = code }
        findViewById<View>(R.id.otp_submit).setOnClickListener { vm.confirm() }
        findViewById<View>(R.id.otp_resend_sms).setOnClickListener { vm.resend(OtpChannel.SMS) }
        findViewById<View>(R.id.otp_resend_wa).setOnClickListener { vm.resend(OtpChannel.WHATSAPP) }
        findViewById<TextView>(R.id.otp_hint).apply {
            val h = flavor.otpHint
            isVisible = h != null
            if (h != null) setText(h)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.ui.collect { render() } }
                launch { vm.signedIn.collect { signedIn() } }
            }
        }
    }

    private fun signedIn() {
        when (intent.getStringExtra(LoginActivity.EXTRA_NEXT)) {
            Screens.LOGIN_NEXT_ONBOARDING -> startActivity(Screens.permission(this, PermissionKind.Location, step = 1, onboarding = true))
            Screens.LOGIN_NEXT_REPORT -> startActivity(Screens.report(this))
        }
        setResult(Activity.RESULT_OK)
        finish()
    }

    private fun render() {
        val left = vm.attemptsLeft
        val error = vm.error
        if (input.text != vm.code) input.text = vm.code
        input.setError(left != null)
        input.isEnabled = !vm.busy && left != 0
        findViewById<TextView>(R.id.otp_status).apply {
            val (icon, text, color, appearance) = when {
                left != null -> listOf("error", getString(R.string.otp_wrong, left), DsR.color.sigap_error, DsR.style.TextAppearance_Sigap_LabelM)
                error != null -> listOf("error", getString(error), DsR.color.sigap_error, DsR.style.TextAppearance_Sigap_LabelM)
                else -> listOf("sms", getString(R.string.otp_autofill), DsR.color.sigap_ink_3, DsR.style.TextAppearance_Sigap_BodyS)
            }
            setTextAppearance(appearance as Int)
            setTextColor(sigapColor(color as Int))
            this.text = text as String
            setCompoundDrawablesRelativeWithIntrinsicBounds(
                SymbolDrawable(context, icon as String, 16f, filled = icon == "error").apply { setTint(sigapColor(color)) }, null, null, null,
            )
        }
        val resendIn = vm.resendIn
        findViewById<TextView>(R.id.otp_resend_in).apply {
            isVisible = resendIn > 0
            text = getString(R.string.otp_resend_in, resendIn / 60, resendIn % 60)
        }
        findViewById<View>(R.id.otp_resend).isVisible = resendIn == 0
        findViewById<View>(R.id.otp_submit).isEnabled = !vm.busy && left != 0 && vm.code.length == OTP_LENGTH
    }

    companion object {
        fun intent(context: Context, phone: String, next: String): Intent = Intent(context, OtpActivity::class.java)
            .putExtra(OtpViewModel.ARG_PHONE, phone)
            .putExtra(LoginActivity.EXTRA_NEXT, next)
    }
}
