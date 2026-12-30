package id.sigapri.ui

import android.content.Context
import id.sigapri.core.model.Category
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MediaKind
import id.sigapri.designsystem.view.FeedMediaItem
import coil3.load
import java.time.Instant

/* Pemetaan model → teks untuk layout XML. */

fun Context.categoryText(c: Category): String = getString(c.key.labelRes)

/** Label kategori kejadian: subtipe untuk Lainnya ("Pohon tumbang"), selain itu kategori. */
fun Context.incidentCategoryText(i: Incident): String =
    i.subtype?.takeIf { i.canonicalCategory == Category.OTHER }?.let { getString(it.key.labelRes) } ?: categoryText(i.canonicalCategory)

/** Label pin (data.js `pinLabel`): "Belum terkonfirmasi", "Mereda · 3 jam lalu"; Berlangsung tanpa label. */
fun Context.pinLabelText(i: Incident, now: Instant): String? {
    val status = getString(i.status.key.labelRes)
    val sep = getString(id.sigapri.designsystem.R.string.sigap_meta_separator)
    return when (i.status) {
        IncidentStatus.ACTIVE -> null
        IncidentStatus.SINGLE_REPORT -> status
        else -> statusMeta(i, now)?.let { status + sep + it } ?: status
    }
}

fun Incident.feedMedia(): List<FeedMediaItem> = mediaPreview.map { FeedMediaItem(video = it.kind == MediaKind.VIDEO, sensitive = it.sensitive, url = it.thumbUrl) }

/** Pratinjau foto draf dari berkas lokal. [T3] di luar materi: Coil (memuat gambar, MATERI_MTS.md §2 "Load gambar"). */
fun id.sigapri.designsystem.view.MediaTileView.showImage(file: java.io.File) {
    image.load(file)
    setImageShown(true)
}

/** Foto dari server; placeholder bergaris bertahan sampai berhasil dimuat. [T3] Coil. */
fun id.sigapri.designsystem.view.MediaTileView.showImage(url: String) {
    image.visibility = android.view.View.VISIBLE // Coil menunggu ukuran view; GONE tidak pernah diukur
    image.load(url) { listener(onSuccess = { _, _ -> setImageShown(true) }) }
}
