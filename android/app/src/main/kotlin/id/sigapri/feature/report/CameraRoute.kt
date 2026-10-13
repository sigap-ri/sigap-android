package id.sigapri.feature.report

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.repository.ReportLimits
import id.sigapri.core.media.PhotoStaging
import id.sigapri.core.media.StagedPhoto
import id.sigapri.core.model.SigapJson
import id.sigapri.designsystem.component.screen.CameraFrame
import id.sigapri.designsystem.component.screen.CameraPreviewPlaceholder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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

/**
 * Kamera mode foto (capture.jsx) dengan CameraX + Photo Picker sistem (tanpa izin penyimpanan). [count] = foto yang
 * sudah ada di form; sisa kuota (maks 3) membatasi jumlah foto yang bisa diambil dari galeri. [onDone] menerima foto
 * yang sudah diproses; [onClose] = batal.
 */
@Composable
fun CameraRouteScreen(
    count: Int,
    onClose: () -> Unit,
    onDone: (List<FormPhoto>) -> Unit,
    vm: CameraViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val remaining = (ReportLimits.MAX_PHOTOS - count).coerceAtLeast(1)
    var granted by remember { mutableStateOf(hasCamera(context)) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var front by rememberSaveable { mutableStateOf(false) }
    var flash by rememberSaveable { mutableStateOf(false) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok }
    LaunchedEffect(Unit) {
        if (!granted && !asked) {
            asked = true
            permission.launch(Manifest.permission.CAMERA)
        }
    }
    val pickMany = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxOf(2, remaining))) { uris ->
        if (uris.isNotEmpty()) vm.stageUris(context.contentResolver, uris.take(remaining), onDone)
    }
    val pickOne = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.stageUris(context.contentResolver, listOf(uri), onDone)
    }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    LaunchedEffect(flash) { imageCapture.flashMode = if (flash) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF }

    CameraFrame(
        photoNumber = count + 1,
        onClose = onClose,
        onShutter = {
            scope.launch {
                val file = File(context.cacheDir, "capture-${System.currentTimeMillis()}.jpg")
                if (runCatching { imageCapture.takePictureTo(context, file) }.isSuccess) vm.stageFile(file, onDone)
            }
        },
        onGallery = {
            val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            if (remaining > 1) pickMany.launch(request) else pickOne.launch(request)
        },
        onSwitchCamera = { front = !front },
        onToggleFlash = { flash = !flash },
        flashOn = flash,
        shutterEnabled = granted && !busy,
        switchEnabled = granted,
        preview = {
            if (granted) CameraPreview(imageCapture, useFront = front) else CameraPreviewPlaceholder()
        },
    )
}

private fun hasCamera(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** Pratinjau CameraX di Compose (`camera-compose`); kamera dilepas saat layar ditutup. */
@Composable
private fun CameraPreview(imageCapture: ImageCapture, useFront: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var request by remember { mutableStateOf<SurfaceRequest?>(null) }
    val preview = remember { Preview.Builder().build().apply { setSurfaceProvider { request = it } } }
    DisposableEffect(lifecycleOwner, useFront) {
        var provider: ProcessCameraProvider? = null
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            provider = future.get().also { p ->
                p.unbindAll()
                val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                runCatching { p.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture) }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { provider?.unbindAll() }
    }
    request?.let { CameraXViewfinder(surfaceRequest = it, modifier = Modifier.fillMaxSize()) }
}

/** Memotret ke [file] (JPEG). */
private suspend fun ImageCapture.takePictureTo(context: Context, file: File) = suspendCancellableCoroutine { cont ->
    takePicture(
        ImageCapture.OutputFileOptions.Builder(file).build(),
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) { if (cont.isActive) cont.resume(Unit) }
            override fun onError(exception: ImageCaptureException) { if (cont.isActive) cont.resumeWithException(exception) }
        },
    )
}
