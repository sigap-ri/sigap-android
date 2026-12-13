package id.sigapri.feature.report

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.media.PhotoStaging
import id.sigapri.core.media.StagedPhoto
import id.sigapri.core.model.SigapJson
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Memproses foto kamera/galeri lewat [PhotoStaging] (EXIF terbuang) sebelum dikembalikan ke form. */
@HiltViewModel
class CameraViewModel @Inject constructor(private val staging: PhotoStaging) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun stageFile(file: File, onDone: (List<FormPhoto>) -> Unit) = launchStaging({ listOf(staging.stage(file)) }, onDone)

    fun stageUris(resolver: ContentResolver, uris: List<Uri>, onDone: (List<FormPhoto>) -> Unit) =
        launchStaging({ uris.mapNotNull { uri -> resolver.openInputStream(uri)?.let { staging.stage(it) } } }, onDone)

    private fun launchStaging(block: suspend () -> List<StagedPhoto>, onDone: (List<FormPhoto>) -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val photos = runCatching { block() }.getOrDefault(emptyList()).map { FormPhoto(it.path, it.bytes, it.capturedAt) }
            _busy.value = false
            onDone(photos)
        }
    }
}

/** Hasil kamera untuk entri form: JSON daftar [FormPhoto] (kosong = dibatalkan). */
fun encodePhotos(photos: List<FormPhoto>): String = SigapJson.encodeToString(ReportFormViewModel.PhotoListSerializer, photos)
