package id.sigapri.feature.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AuditEntry
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.PublicReport
import id.sigapri.designsystem.view.SigapSheetFragment
import id.sigapri.designsystem.view.bindAudit
import id.sigapri.designsystem.view.bindReportItem
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.key
import kotlinx.coroutines.launch
import java.time.Duration
import id.sigapri.designsystem.R as DsR

/*
 * Daftar Laporan warga & Riwayat perubahan di Detail (Keputusan #32): tampil langsung di tab Informasi bila masih
 * sedikit, selebihnya dibuka di [DetailListSheet] lewat baris navigasi. Pengisian dipakai bersama keduanya.
 */

/** Laporan dianggap "terlambat terkirim" bila diterima server ≥ 5 menit setelah dilaporkan → tampil dua waktu. */
private val LATE_SEND: Duration = Duration.ofMinutes(5)

internal fun LinearLayout.hairline(insetRes: Int, colorRes: Int = DsR.color.sigap_line): View = View(context).apply {
    setBackgroundColor(context.sigapColor(colorRes))
    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(DsR.dimen.sigap_layout_hairline)).apply {
        marginStart = resources.getDimensionPixelSize(insetRes)
    }
}

/**
 * Nama tampilan anonim. Kontrak belum punya flag `is_anonymous` (dicatat di docs/api-gaps.md, Keputusan #34), jadi
 * dikenali dari nama kosong atau berakhiran "(anonim)" seperti yang dikirim server/fake.
 */
internal fun isAnonymousName(name: String?): Boolean = name.isNullOrBlank() || name.trim().endsWith("(anonim)", ignoreCase = true)

/** Isi [this] dengan laporan warga (item `sigap_item_report`, garis pemisah ber-inset). */
internal fun LinearLayout.renderReports(reports: List<PublicReport>, onReport: ((PublicReport) -> Unit)?) {
    removeAllViews()
    val inflater = LayoutInflater.from(context)
    reports.forEachIndexed { i, r ->
        if (i > 0) addView(hairline(DsR.dimen.sigap_layout_report_divider_inset))
        val late = Duration.between(r.reportedAt, r.receivedAt) >= LATE_SEND
        val v = inflater.inflate(DsR.layout.sigap_item_report, this, false)
        v.bindReportItem(
            name = r.displayName,
            text = r.text,
            reportedAt = SigapFormat.clock(r.reportedAt),
            distance = r.distanceM?.let { context.getString(R.string.detail_distance_from, SigapFormat.distance(it.toDouble())) },
            sentAt = if (late) SigapFormat.clock(r.receivedAt) else null,
            media = r.photoCount.takeIf { it > 0 }?.let { context.getString(R.string.detail_photos_count, it) },
            onReport = onReport?.let { { it(r) } },
            anonymous = isAnonymousName(r.displayName),
        )
        addView(v)
    }
}

/** Isi [this] dengan riwayat perubahan (item `sigap_item_audit`, garis waktu). */
internal fun LinearLayout.renderChanges(changes: List<AuditEntry>) {
    removeAllViews()
    val inflater = LayoutInflater.from(context)
    changes.forEachIndexed { i, ch ->
        val v = inflater.inflate(DsR.layout.sigap_item_audit, this, false)
        v.bindAudit(ch.actorDisplay, ch.action, ch.kind.key, ch.official, ch.reason, SigapFormat.clock(ch.occurredAt), i == changes.lastIndex)
        addView(v)
    }
}

/**
 * Sheet daftar lengkap Laporan warga / Riwayat dari Detail. Data dari [DetailViewModel] milik Activity (tidak dimuat
 * ulang); "Laporkan" pada laporan membuka sheet penyalahgunaan milik [DetailActivity]. [T2] Fragment (MATERI_MTS.md S8).
 */
class DetailListSheet : SigapSheetFragment() {
    enum class Kind { Reports, Changes }

    override val contentLayout = R.layout.sheet_detail_list
    override val sheetTitle: CharSequence get() = getString(if (kind == Kind.Reports) R.string.detail_reports else R.string.detail_changes)

    private val vm: DetailViewModel by activityViewModels()
    private val kind: Kind get() = Kind.valueOf(requireArguments().getString(ARG_KIND)!!)

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<TextView>(R.id.detail_list_title).text = sheetTitle
        val note = view.findViewById<TextView>(R.id.detail_list_note)
        val list = view.findViewById<LinearLayout>(R.id.detail_list_items)
        if (kind == Kind.Changes) {
            // Riwayat di dalam kartu (seperti sebelumnya di Detail).
            list.setBackgroundResource(DsR.drawable.sigap_bg_card_lg)
            val pad = resources.getDimensionPixelSize(DsR.dimen.sigap_space_4)
            list.setPadding(pad, pad, pad, pad)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { s ->
                    val detail = s.detail ?: return@collect
                    when (kind) {
                        Kind.Reports -> {
                            note.text = getString(R.string.detail_reports_aside, s.incident?.reportCount ?: detail.reports.size)
                            val host = (activity as? DetailActivity)?.takeIf { it.flags.fullBackend }
                            list.renderReports(detail.reports, onReport = host?.let { h -> { r -> h.openAbuseSheet(ContentTarget.REPORT, r.id) } })
                        }
                        Kind.Changes -> {
                            note.text = getString(R.string.detail_changes_aside, detail.changes.size)
                            list.renderChanges(detail.changes)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val TAG = "detail_list"
        private const val ARG_KIND = "kind"

        fun of(kind: Kind) = DetailListSheet().apply { arguments = bundleOf(ARG_KIND to kind.name) }
    }
}
