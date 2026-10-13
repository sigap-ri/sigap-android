package id.sigapri.core.media

import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.SigapClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.time.Instant

/** Foto yang sudah diproses dan siap masuk outbox. */
data class StagedPhoto(val path: String, val bytes: Long, val capturedAt: Instant)

/**
 * Menyiapkan foto form Lapor (kamera atau galeri) di penyimpanan privat aplikasi `outbox-photos/`:
 * decode → putar sesuai orientasi → perkecil → JPEG baru lewat [PhotoProcessor], sehingga EXIF (GPS, merek, waktu)
 * sudah terbuang SEBELUM foto disimpan ke outbox (CLAUDE.md » Offline-first). Berkas sumber sementara dihapus.
 */
class PhotoStaging(
    private val dir: File,
    private val ids: IdGenerator,
    private val clock: SigapClock,
    private val processor: PhotoProcessor = PhotoProcessor(),
) {
    /** Memproses berkas [source] (mis. hasil kamera di cache); [source] dihapus setelahnya. */
    suspend fun stage(source: File): StagedPhoto = withContext(Dispatchers.IO) {
        try {
            val out = File(dir.apply { mkdirs() }, ids.newId() + ".jpg")
            val bytes = processor.process(source, out)
            StagedPhoto(out.path, bytes, clock.now())
        } finally {
            source.delete()
        }
    }

    /** Memproses aliran (mis. dari Photo Picker) lewat berkas sementara di [dir]. */
    suspend fun stage(input: InputStream): StagedPhoto {
        val temp = withContext(Dispatchers.IO) {
            File(dir.apply { mkdirs() }, "tmp-" + ids.newId()).also { f -> input.use { src -> f.outputStream().use { src.copyTo(it) } } }
        }
        return stage(temp)
    }

    /** Membuang foto draf yang tidak jadi dikirim (form ditutup). Foto yang sudah di outbox tidak disentuh. */
    suspend fun discard(paths: Collection<String>) = withContext(Dispatchers.IO) {
        paths.forEach { p -> File(p).takeIf { it.parentFile == dir }?.delete() }
    }
}
