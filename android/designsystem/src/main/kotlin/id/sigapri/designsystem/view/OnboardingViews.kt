package id.sigapri.designsystem.view

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import id.sigapri.designsystem.R

/*
 * Komponen onboarding & masuk versi View (padanan forms/OtpInput.kt, navigation/PageDots.kt, forms/TextFields.kt
 * PhoneField). [T2] mirip: EditText + LinearLayout (S4).
 */

/**
 * Input kode OTP 6 kotak (OtpInput): kotak 44×56 radius 12, aktif garis 2dp brand-800, terisi brand-200, error 2dp
 * error; angka 22sp tebal. EditText asli tak terlihat menangani fokus, IME angka, dan isi otomatis SMS.
 */
class OtpInputView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private val length = 6
    private val boxes: List<TextView>
    val editText: EditText
    private var error = false
    var onComplete: ((String) -> Unit)? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.sigap_view_otp, this, true)
        boxes = listOf(R.id.sigap_otp_box_0, R.id.sigap_otp_box_1, R.id.sigap_otp_box_2, R.id.sigap_otp_box_3, R.id.sigap_otp_box_4, R.id.sigap_otp_box_5).map { findViewById(it) }
        editText = findViewById(R.id.sigap_otp_input)
        editText.doAfterTextChanged { s ->
            render()
            if (s?.length == length) onComplete?.invoke(s.toString())
        }
        editText.setOnFocusChangeListener { _, _ -> render() }
        setOnClickListener { focusInput() }
        render()
    }

    /**
     * EditText match_parent tidak diukur ulang oleh FrameLayout wrap_content bila hanya satu anak match_parent (lebarnya
     * jadi 0 → tidak bisa diketuk/difokus). Ukur ulang setinggi & selebar baris kotak.
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        editText.measure(
            MeasureSpec.makeMeasureSpec(measuredWidth - paddingLeft - paddingRight, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(measuredHeight - paddingTop - paddingBottom, MeasureSpec.EXACTLY),
        )
    }

    var text: String
        get() = editText.text?.toString().orEmpty()
        set(v) { if (v != text) { editText.setText(v); editText.setSelection(v.length) } }

    fun setError(on: Boolean) { error = on; render() }

    fun focusInput() {
        editText.requestFocus()
        context.getSystemService(InputMethodManager::class.java)?.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        editText.isEnabled = enabled
        render()
    }

    private fun render() {
        val value = text
        val cur = minOf(value.length, length - 1)
        val focused = editText.isFocused
        boxes.forEachIndexed { i, b ->
            val active = focused && i == cur
            val digit = value.getOrNull(i)
            val border = when {
                error -> R.color.sigap_error
                active -> R.color.sigap_brand_800
                digit != null -> R.color.sigap_brand_200
                else -> R.color.sigap_line_strong
            }
            b.background = context.roundedBg(
                context.sigapColor(if (isEnabled) R.color.sigap_white else R.color.sigap_paper_2),
                context.resources.getDimension(R.dimen.sigap_radius_md),
                context.sigapColor(border),
                dpi(if (active || error) 2f else 1f),
            )
            b.text = digit?.toString() ?: if (active) "|" else ""
            b.setTextColor(context.sigapColor(if (digit != null) R.color.sigap_ink_1 else R.color.sigap_brand_800))
        }
    }
}

/** Titik halaman (PageDots): aktif 24×8 brand-800, lain 8×8 line-strong, jarak 6. Dibacakan "Halaman N dari M". */
class PageDotsView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun bind(count: Int, index: Int) {
        removeAllViews()
        repeat(count) { i ->
            addView(View(context).apply {
                background = context.roundedBg(context.sigapColor(if (i == index) R.color.sigap_brand_800 else R.color.sigap_line_strong), dp(4f))
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LayoutParams(dpi(if (i == index) 24f else 8f), dpi(8f)).apply { if (i > 0) marginStart = dpi(6f) })
        }
        contentDescription = context.getString(R.string.sigap_page_dots, index + 1, count)
    }
}

/**
 * Field nomor HP (PhoneField.jsx): label, prefiks "+62" tetap dengan pemisah, keyboard angka, nilai digit tanpa 0 di
 * depan (maks 12). Tampilan "812 3456 7890". Helper / error di bawah.
 */
class PhoneFieldView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val box: View
    val editText: EditText
    private val support: TextView
    private var helper: CharSequence? = null
    private var formatting = false

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.sigap_view_phone_field, this, true)
        box = findViewById(R.id.sigap_phone_box)
        editText = findViewById(R.id.sigap_phone_input)
        support = findViewById(R.id.sigap_phone_support)
        editText.setOnFocusChangeListener { _, _ -> renderBox(null) }
        renderBox(null)
    }

    /** Digit tersimpan (tanpa spasi, tanpa 0 di depan). */
    val digits: String get() = normalize(editText.text?.toString().orEmpty())

    fun doAfterDigitsChanged(action: (String) -> Unit) {
        editText.doAfterTextChanged { e ->
            if (formatting) return@doAfterTextChanged
            val d = normalize(e?.toString().orEmpty())
            val shown = d.mapIndexed { i, ch -> if (i == 3 || i == 7) " $ch" else "$ch" }.joinToString("")
            if (shown != e.toString()) {
                formatting = true
                editText.setText(shown)
                editText.setSelection(shown.length)
                formatting = false
            }
            action(d)
        }
    }

    fun setHelper(text: CharSequence?) { helper = text; support.text = text; support.setTextColor(context.sigapColor(R.color.sigap_ink_3)) }

    fun setError(text: CharSequence?) {
        renderBox(text)
        if (text != null) {
            support.text = text
            support.setTextColor(context.sigapColor(R.color.sigap_error))
        } else {
            setHelper(helper)
        }
    }

    private fun renderBox(err: CharSequence?) {
        val focused = editText.isFocused
        val (w, c) = when {
            err != null -> 2f to R.color.sigap_error
            focused -> 2f to R.color.sigap_brand_800
            else -> 1f to R.color.sigap_line_strong
        }
        box.background = context.roundedBg(context.sigapColor(R.color.sigap_white), context.resources.getDimension(R.dimen.sigap_radius_md), context.sigapColor(c), dpi(w))
    }

    private fun normalize(input: String) = input.filter { it.isDigit() }.trimStart('0').take(12)
}
