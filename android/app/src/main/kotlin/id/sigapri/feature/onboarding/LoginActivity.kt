package id.sigapri.feature.onboarding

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
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.remote.AuthRules
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapTextField
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Masuk / daftar dengan email + kata sandi (akun sigap-be; menggantikan OTP nomor HP di onboarding.jsx `LoginPhone`,
 * docs/visual-diff.md). [EXTRA_NEXT] = tujuan setelah masuk (onboarding / lapor / kembali).
 */
@AndroidEntryPoint
class LoginActivity : AppCompatActivity() {
    @Inject lateinit var flags: FeatureFlags
    @Inject lateinit var flavor: FlavorNavigation

    private val vm: LoginViewModel by viewModels()
    private val next get() = intent.getStringExtra(EXTRA_NEXT) ?: Screens.LOGIN_NEXT_BACK

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        findViewById<View>(R.id.login_root).padSystemBars(ime = true)
        val name = findViewById<SigapTextField>(R.id.login_name)
        val email = findViewById<SigapTextField>(R.id.login_email)
        val password = findViewById<SigapTextField>(R.id.login_password)
        vm.ui.value.let { name.text = it.name; email.text = it.email; password.text = it.password }
        name.doAfterTextChanged { vm.updateName(it) }
        email.doAfterTextChanged { vm.updateEmail(it) }
        password.doAfterTextChanged { vm.updatePassword(it) }
        name.editText.setAutofillHints(View.AUTOFILL_HINT_NAME)
        email.editText.setAutofillHints(View.AUTOFILL_HINT_EMAIL_ADDRESS)
        password.editText.setAutofillHints(View.AUTOFILL_HINT_PASSWORD)
        findViewById<View>(R.id.login_submit).setOnClickListener { vm.submit() }
        // Keyboard mengambang tidak memberi inset IME, jadi tombol bisa tertutup (temuan galeri 2026-12-17); aksi IME
        // tetap bisa mengirim.
        password.editText.imeOptions = EditorInfo.IME_ACTION_DONE
        password.editText.setOnEditorActionListener { _, actionId, _ ->
            (actionId == EditorInfo.IME_ACTION_DONE).also { if (it) vm.submit() }
        }
        findViewById<View>(R.id.login_switch).setOnClickListener { vm.toggleMode() }
        findViewById<View>(R.id.login_guest).apply { isVisible = flags.fullBackend; setOnClickListener { guest() } }
        findViewById<View>(R.id.login_guest_hint).isVisible = flags.fullBackend
        findViewById<TextView>(R.id.login_hint).apply {
            flavor.loginHint?.let(::setText)
            isVisible = flavor.loginHint != null
        }
        findViewById<TextView>(R.id.login_agree).apply {
            text = agreeText()
            movementMethod = LinkMovementMethod.getInstance()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.ui.collect(::render) }
                launch { vm.signedIn.collect { signedIn() } }
            }
        }
    }

    private fun render(s: LoginUi) {
        findViewById<TextView>(R.id.login_title).setText(if (s.signUp) R.string.login_title_sign_up else R.string.login_title)
        findViewById<View>(R.id.login_name).isVisible = s.signUp
        findViewById<SigapTextField>(R.id.login_email).setError(s.emailError?.let(::getString))
        findViewById<SigapTextField>(R.id.login_password).apply {
            setHelper(if (s.signUp) getString(R.string.login_password_helper, AuthRules.PASSWORD_MIN) else null)
            setError(s.passwordError?.let(::getString))
        }
        findViewById<SigapButton>(R.id.login_submit).apply {
            setText(if (s.signUp) R.string.login_submit_sign_up else R.string.login_submit)
            isEnabled = s.canSubmit
        }
        findViewById<SigapButton>(R.id.login_switch).setText(if (s.signUp) R.string.login_to_sign_in else R.string.login_to_sign_up)
    }

    private fun signedIn() {
        when (next) {
            Screens.LOGIN_NEXT_ONBOARDING -> startActivity(Screens.permission(this, PermissionKind.Location, step = 1, onboarding = true))
            Screens.LOGIN_NEXT_REPORT -> startActivity(Screens.report(this))
        }
        finish()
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
