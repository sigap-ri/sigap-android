package id.sigapri.platform

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage

/**
 * Alamat isi foto laporan (`GET /v1/photos/{id}`, V44). Prod: backend memeriksa hak akses lalu mengirim JPEG tanpa EXIF.
 * Mock: null → placeholder bergaris prototipe (fixture tidak punya file foto).
 */
fun interface PhotoUrls {
    fun of(photoId: String): String?
}

/** Disediakan [id.sigapri.MainActivity] dari modul flavor. */
val LocalPhotoUrls = staticCompositionLocalOf { PhotoUrls { null } }

/**
 * Isi foto [photoId] dari server untuk slot `image` (MediaTile, penampil foto), atau null bila flavor tidak punya foto —
 * pemanggil lalu menampilkan placeholder. Lapisan "konten sensitif" tetap diatur pemanggil.
 */
@Composable
fun remotePhoto(photoId: String, contentScale: ContentScale = ContentScale.Crop): (@Composable () -> Unit)? {
    val url = LocalPhotoUrls.current.of(photoId) ?: return null
    return { AsyncImage(model = url, contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize()) }
}
