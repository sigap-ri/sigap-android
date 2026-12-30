package id.sigapri.designsystem.view

import android.content.Context
import android.text.InputFilter
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.Checkable
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import id.sigapri.designsystem.R

/*
 * Kontrol form View system (padanan component/forms/TextFields.kt + Controls.kt). Isi input body-l (≥ 16 sp, CLAUDE.md),
 * radius 12, garis 1dp line-strong / fokus 2dp brand-800 (`drawable/sigap_bg_field`).
 * [T2] mirip: EditText + LinearLayout (MATERI_MTS.md S4) & komponen Text field Material 3 (§3.2).
 */

/** Label field (14/20 bold ink-1). */
private fun Context.fieldLabel(): TextView = sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)

/**
 * Field teks banyak baris (TextArea.jsx): label opsional, isi minimal [rows] baris, penghitung "n/maks" di kanan bawah,
 * helper di kiri. Atribut XML: `android:hint`, `app:fieldLabel`, `app:fieldHelper`, `android:maxLength`, `android:minLines`.
 */
class SigapTextArea @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val label = context.fieldLabel()
    val editText: EditText = EditText(context)
    private val helper = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)
    private val counter = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)
    /** Batas karakter (XML `android:maxLength`, bawaan 500); bisa diubah dari kode, mis. komentar 280. */
    var maxLength = 500
        set(value) { field = value; editText.filters = arrayOf(InputFilter.LengthFilter(value)); updateCounter() }

    init {
        orientation = VERTICAL
        var rows = 4
        context.withStyledAttributes(attrs, R.styleable.SigapField) {
            getString(R.styleable.SigapField_fieldLabel)?.let { label.text = it }
            getString(R.styleable.SigapField_fieldHelper)?.let { helper.text = it }
            getString(R.styleable.SigapField_android_hint)?.let { editText.hint = it }
            maxLength = getInt(R.styleable.SigapField_android_maxLength, 500)
            rows = getInt(R.styleable.SigapField_android_minLines, 4)
        }
        label.isVisible = !label.text.isNullOrEmpty()
        addView(label, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dpi(6f) })
        editText.apply {
            setTextAppearance(R.style.TextAppearance_Sigap_BodyL)
            setTextColor(context.sigapColor(R.color.sigap_ink_1))
            setHintTextColor(context.sigapColor(R.color.sigap_ink_3))
            setBackgroundResource(R.drawable.sigap_bg_field)
            setPaddingRelative(dpi(14f), dpi(12f), dpi(14f), dpi(12f))
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = rows
            isVerticalScrollBarEnabled = true
            filters = arrayOf(InputFilter.LengthFilter(maxLength))
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            if (!label.text.isNullOrEmpty()) contentDescription = label.text
        }
        addView(editText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        val row = LinearLayout(context).apply { orientation = HORIZONTAL }
        row.addView(helper, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dpi(12f) })
        row.addView(counter, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6f) })
        editText.doAfterTextChanged { updateCounter() }
        updateCounter()
    }

    var text: String
        get() = editText.text?.toString().orEmpty()
        set(value) { if (value != text) { editText.setText(value); editText.setSelection(editText.text.length) } }

    fun setHelper(text: CharSequence?) { helper.text = text }
    fun setHint(text: CharSequence?) { editText.hint = text }

    fun doAfterTextChanged(action: (String) -> Unit) = editText.doAfterTextChanged { action(it?.toString().orEmpty()) }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        editText.isEnabled = enabled
    }

    /**
     * Penghitung "n/maks" hanya tampil setelah isi mencapai bagian ini dari batas (0 = selalu tampil). Kolom komentar
     * memakai 0,8 supaya "0/280" tidak memenuhi layar (Keputusan #34).
     */
    var counterThreshold: Float = 0f
        set(value) { field = value; updateCounter() }

    private fun updateCounter() {
        val n = editText.text?.length ?: 0
        counter.text = context.getString(R.string.sigap_counter, n, maxLength)
        counter.visibility = if (n >= maxLength * counterThreshold) View.VISIBLE else View.INVISIBLE
    }
}

/**
 * Field teks satu baris (TextField.jsx): tinggi 56, ikon depan opsional (`app:symbol`), error mengganti helper dan
 * mewarnai garis (2dp `error`).
 */
class SigapTextField @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val label = context.fieldLabel()
    val editText: EditText = EditText(context)
    private val support = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private val supportIcon = SigapIconView(context).apply { icon = "error"; filled = true; setIconSizePx(dpi(16f)); setTextColor(context.sigapColor(R.color.sigap_error)) }
    private val supportText = TextView(context)
    private var helperText: CharSequence? = null
    private var errorText: CharSequence? = null

    init {
        orientation = VERTICAL
        var symbol: String? = null
        context.withStyledAttributes(attrs, R.styleable.SigapField) {
            getString(R.styleable.SigapField_fieldLabel)?.let { label.text = it }
            helperText = getString(R.styleable.SigapField_fieldHelper)
            getString(R.styleable.SigapField_android_hint)?.let { editText.hint = it }
            symbol = getString(R.styleable.SigapField_symbol)
            val type = getInt(R.styleable.SigapField_android_inputType, InputType.TYPE_CLASS_TEXT)
            editText.inputType = type
            val max = getInt(R.styleable.SigapField_android_maxLength, -1)
            if (max > 0) editText.filters = arrayOf(InputFilter.LengthFilter(max))
        }
        label.isVisible = !label.text.isNullOrEmpty()
        addView(label, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dpi(6f) })
        editText.apply {
            setTextAppearance(R.style.TextAppearance_Sigap_BodyL)
            setTextColor(context.sigapColor(R.color.sigap_ink_1))
            setHintTextColor(context.sigapColor(R.color.sigap_ink_3))
            setBackgroundResource(R.drawable.sigap_bg_field)
            maxLines = 1
            isSingleLine = true
            // isSingleLine mengganti transformationMethod, jadi penyamaran kata sandi dipasang ulang setelahnya.
            if (inputType and InputType.TYPE_MASK_VARIATION == InputType.TYPE_TEXT_VARIATION_PASSWORD) {
                transformationMethod = PasswordTransformationMethod.getInstance()
            }
            // Tinggi 56 lewat minimumHeight (View), bukan TextView.minHeight: setSingleLine() memanggil setLines(1)
            // yang menimpa minHeight sehingga field menipis (temuan galeri 2026-12-17).
            minimumHeight = dpi(56f)
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPaddingRelative(dpi(if (symbol != null) 12f else 14f), 0, dpi(14f), 0)
            if (!label.text.isNullOrEmpty()) contentDescription = label.text
            symbol?.let {
                setCompoundDrawablesRelativeWithIntrinsicBounds(SymbolDrawable(context, it, 20f).apply { setTint(context.sigapColor(R.color.sigap_ink_2)) }, null, null, null)
                compoundDrawablePadding = dpi(10f)
            }
        }
        addView(editText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        support.addView(supportIcon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(4f) })
        support.addView(supportText)
        addView(support, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6f) })
        renderSupport()
    }

    var text: String
        get() = editText.text?.toString().orEmpty()
        set(value) { if (value != text) { editText.setText(value); editText.setSelection(editText.text.length) } }

    fun doAfterTextChanged(action: (String) -> Unit) = editText.doAfterTextChanged { action(it?.toString().orEmpty()) }

    fun setHelper(text: CharSequence?) { helperText = text; renderSupport() }

    /** null = tanpa error. */
    fun setError(text: CharSequence?) {
        if (text == errorText) return
        errorText = text
        renderSupport()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        editText.isEnabled = enabled
    }

    private fun renderSupport() {
        val err = errorText
        editText.setBackgroundResource(if (err != null) R.drawable.sigap_bg_field_error else R.drawable.sigap_bg_field)
        supportIcon.isVisible = err != null
        if (err != null) {
            supportText.setTextAppearance(R.style.TextAppearance_Sigap_LabelM)
            supportText.setTextColor(context.sigapColor(R.color.sigap_error))
            supportText.text = err
            support.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_ASSERTIVE
        } else {
            supportText.setTextAppearance(R.style.TextAppearance_Sigap_BodyS)
            supportText.setTextColor(context.sigapColor(R.color.sigap_ink_3))
            supportText.text = helperText
        }
        support.isVisible = err != null || !helperText.isNullOrEmpty()
    }
}

/**
 * Pilihan radio berbentuk kartu (RadioOption di Controls.kt): tinggi min 56, lingkaran 20 (garis 2) + titik 10,
 * label title-s + keterangan body-s. Terpilih = brand-50 + garis 1,5 brand-800. Satu grup dikelola pemanggil.
 */
class RadioOptionView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs), Checkable {
    private var checked = false
    private val dot = View(context)
    private val title = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)
    private val desc = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_2)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(56f)
        setPaddingRelative(dpi(14f), dpi(12f), dpi(14f), dpi(12f))
        setBackgroundResource(R.drawable.sigap_bg_radio_option)
        foreground = context.getDrawable(R.drawable.sigap_ripple_md)
        isClickable = true
        isFocusable = true
        addView(dot, LayoutParams(dpi(20f), dpi(20f)).apply { marginEnd = dpi(14f) })
        val col = LinearLayout(context).apply { orientation = VERTICAL }
        col.addView(title)
        col.addView(desc, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(2f) })
        addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        context.withStyledAttributes(attrs, intArrayOf(android.R.attr.text)) { getString(0)?.let { title.text = it } }
        desc.isVisible = false
        renderDot()
    }

    fun bind(label: CharSequence, description: CharSequence? = null) {
        title.text = label
        desc.text = description
        desc.isVisible = description != null
    }

    /** Elemen di ujung kanan (mis. glyph status pada sheet ubah status petugas). */
    fun setTrailing(view: View) {
        addView(view, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = dpi(8f) })
    }

    override fun setChecked(checked: Boolean) {
        if (this.checked == checked) return
        this.checked = checked
        refreshDrawableState()
        renderDot()
    }

    override fun isChecked() = checked
    override fun toggle() { isChecked = !checked }

    override fun onCreateDrawableState(extraSpace: Int): IntArray {
        val state = super.onCreateDrawableState(extraSpace + 1)
        if (checked) mergeDrawableStates(state, intArrayOf(android.R.attr.state_checked))
        return state
    }

    override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = android.widget.RadioButton::class.java.name
        info.isCheckable = true
        info.isChecked = checked
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        alpha = if (enabled) 1f else 0.55f
    }

    private fun renderDot() {
        val brand = context.sigapColor(R.color.sigap_brand_800)
        val ring = if (checked) brand else context.sigapColor(R.color.sigap_ink_3)
        dot.background = RadioDotDrawable(ring, if (checked) brand else null, dp(2f), dp(5f))
    }
}

/** Lingkaran radio: cincin [strokePx] + titik isi berjari-jari [dotRadius]. */
private class RadioDotDrawable(private val ring: Int, private val fill: Int?, private val strokePx: Float, private val dotRadius: Float) :
    android.graphics.drawable.Drawable() {
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas: android.graphics.Canvas) {
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = strokePx
        paint.color = ring
        canvas.drawCircle(cx, cy, b.width() / 2f - strokePx / 2f, paint)
        if (fill != null) {
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = fill
            canvas.drawCircle(cx, cy, dotRadius, paint)
        }
    }
    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
}

/** Kelola sekelompok [RadioOptionView] sebagai satu pilihan; [onSelect] menerima indeks. */
fun List<RadioOptionView>.asRadioGroup(selected: Int = -1, onSelect: (Int) -> Unit) {
    forEachIndexed { i, v ->
        v.isChecked = i == selected
        v.setOnClickListener {
            forEachIndexed { j, o -> o.isChecked = j == i }
            onSelect(i)
        }
    }
}
