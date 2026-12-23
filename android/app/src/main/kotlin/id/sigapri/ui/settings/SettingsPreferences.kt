package id.sigapri.ui.settings

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceViewHolder
import androidx.preference.SeekBarPreference
import androidx.recyclerview.widget.RecyclerView
import id.sigapri.R
import id.sigapri.designsystem.view.RadioOptionView
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.CardGroupDecoration
import kotlin.math.roundToInt
import id.sigapri.designsystem.R as DsR

/*
 * Pengaturan bergaya kartu SIGAP (Keputusan #37; preview kanvas "Usulan · Pengaturan gaya kartu"). Tetap Preference
 * library (MATERI_MTS.md S6 [T1]); yang diganti hanya layout baris (preferenceTheme) dan latar kartu (ItemDecoration).
 * [T2] mirip S5: RecyclerView.ItemDecoration menggambar kartu di belakang baris.
 */

private const val DISABLED_ALPHA = 0.5f

/** Pasang gaya kartu pada daftar Preference: tepi samping 16, tanpa garis bawaan, kartu digambar dekorasi. */
fun PreferenceFragmentCompat.applySigapCards() {
    setDivider(null)
    listView.apply {
        val side = resources.getDimensionPixelSize(DsR.dimen.sigap_space_4)
        setPaddingRelative(side, 0, side, resources.getDimensionPixelSize(DsR.dimen.sigap_space_6))
        clipToPadding = false
        addItemDecoration(CardGroupDecoration(context))
    }
}

/** Ikon Material Symbols (glyph font) di ubin baris Pengaturan. */
fun Preference.setSymbol(name: String, sizeDp: Float = 20f, @ColorRes tint: Int = DsR.color.sigap_brand_800) {
    icon = SymbolDrawable(context, name, sizeDp).apply { setTint(context.sigapColor(tint)) }
}

/**
 * Jam senyap: dua kotak "Mulai → Selesai" berdampingan (`sigap_pref_quiet_hours`). Tidak menyimpan nilai sendiri;
 * pemanggil mengisi [from]/[to] dan menangani [onPick] (pemilih jam). Ikut nonaktif bila sakelar jam senyap mati
 * (`app:dependency`).
 */
class QuietHoursPreference @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : Preference(context, attrs) {
    var from: String = ""
        set(value) { if (field != value) { field = value; notifyChanged() } }
    var to: String = ""
        set(value) { if (field != value) { field = value; notifyChanged() } }

    /** `true` = kotak Mulai diketuk. */
    var onPick: ((start: Boolean) -> Unit)? = null

    init {
        layoutResource = R.layout.sigap_pref_quiet_hours
        isPersistent = false
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        bindBox(holder.findViewById(R.id.pref_quiet_from), holder.findViewById(R.id.pref_quiet_from_value) as TextView, R.string.notif_quiet_from, from, true)
        bindBox(holder.findViewById(R.id.pref_quiet_to), holder.findViewById(R.id.pref_quiet_to_value) as TextView, R.string.notif_quiet_to, to, false)
    }

    private fun bindBox(box: View, value: TextView, @StringRes label: Int, time: String, start: Boolean) {
        value.text = time
        box.contentDescription = context.getString(label) + " " + time
        box.alpha = if (isEnabled) 1f else DISABLED_ALPHA
        box.setOnClickListener { onPick?.invoke(start) }
        box.isEnabled = isEnabled
    }
}

/**
 * ListPreference yang pilihannya tampil langsung di kartu (RadioOptionView), tanpa dialog. Nilai tetap disimpan lewat
 * PreferenceDataStore seperti ListPreference biasa. [descriptions] = keterangan per pilihan (urutan `entries`).
 */
class ChoiceListPreference @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : ListPreference(context, attrs) {
    var descriptions: List<CharSequence> = emptyList()
        set(value) { field = value; notifyChanged() }

    init {
        layoutResource = R.layout.sigap_pref_choice
        isSelectable = false
    }

    override fun onClick() = Unit

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        // Akar layout = wadah pilihan. Jangan dicari lewat id: Preference.onBindViewHolder menimpa id itemView.
        val box = holder.itemView as? LinearLayout ?: return
        box.removeAllViews()
        val labels = entries ?: return
        val values = entryValues ?: return
        val gap = context.resources.getDimensionPixelSize(DsR.dimen.sigap_space_1)
        labels.forEachIndexed { i, label ->
            val v = values[i].toString()
            val option = RadioOptionView(context).apply {
                bind(label, descriptions.getOrNull(i))
                setBackgroundResource(R.drawable.bg_pref_choice)
                isChecked = v == value
                setOnClickListener { if (v != value && callChangeListener(v)) value = v }
            }
            box.addView(option, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (i > 0) topMargin = gap
            })
        }
    }
}

/**
 * Slider jarak: nilai besar di kanan judul ikut bergerak saat digeser, batas bawah/atas di bawah slider, nilai dibulatkan
 * ke kelipatan `seekBarIncrement` dan disimpan saat jari diangkat (tombol panah: langsung). [format] = teks nilai.
 */
class RangeSeekBarPreference @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : SeekBarPreference(context, attrs) {
    var format: (Int) -> String = { it.toString() }
        set(value) { field = value; notifyChanged() }
    private var tracking = false

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val bar = holder.findViewById(androidx.preference.R.id.seekbar) as? SeekBar ?: return
        val label = holder.findViewById(android.R.id.summary) as? TextView
        (holder.findViewById(R.id.pref_range_min) as? TextView)?.text = format(min)
        (holder.findViewById(R.id.pref_range_max) as? TextView)?.text = format(max)
        bar.contentDescription = title
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val v = snap(min + progress)
                label?.text = format(v)
                if (!tracking) commit(v)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) { tracking = true }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                tracking = false
                val v = snap(min + seekBar.progress)
                seekBar.progress = v - min
                commit(v)
            }
        })
    }

    private fun snap(v: Int): Int {
        val step = seekBarIncrement.coerceAtLeast(1)
        return (min + ((v - min).toFloat() / step).roundToInt() * step).coerceIn(min, max)
    }

    private fun commit(v: Int) {
        if (v != value && callChangeListener(v)) value = v
    }
}
