package id.sigapri.feature.report

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.repository.ReportLimits
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.StripeDrawable
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import java.io.File
import id.sigapri.designsystem.R as DsR

/**
 * Kamera mode foto (capture.jsx; padanan `CameraRouteScreen` + `CameraFrame` Compose) dengan CameraX `PreviewView`
 * dan Photo Picker sistem (tanpa izin penyimpanan). Izin kamera diminta dengan `registerForActivityResult`
 * (MATERI_MTS.md S11 [T1] pola izin). Hasil = JSON daftar foto yang sudah diproses (EXIF terbuang) lewat
 * `setResult` (S3 [T2] Activity Result).
 * [T3] di luar materi: CameraX — kamera dalam aplikasi tidak ada di slide; dipakai karena foto laporan wajib dan
 * EXIF harus dibuang sebelum disimpan.
 */
@AndroidEntryPoint
class CameraActivity : AppCompatActivity() {
    private val vm: CameraViewModel by viewModels()
    private val imageCapture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    private var front = false
    private var flash = false
    private var granted = false
    private var count = 0
    private val remaining get() = (ReportLimits.MAX_PHOTOS - count).coerceAtLeast(1)

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        render()
        if (ok) bindCamera()
    }
    private val pickMany by lazy {
        registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxOf(2, remaining))) { uris ->
            if (uris.isNotEmpty()) vm.stageUris(contentResolver, uris.take(remaining), ::done)
        }
    }
    private val pickOne = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.stageUris(contentResolver, listOf(uri), ::done)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        count = intent.getIntExtra(EXTRA_COUNT, 0)
        pickMany // daftarkan launcher sebelum STARTED
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)
        savedInstanceState?.let { front = it.getBoolean(KEY_FRONT); flash = it.getBoolean(KEY_FLASH) }
        findViewById<View>(R.id.camera_top).padSystemBars(bottom = false)
        findViewById<View>(R.id.camera_bottom).padSystemBars(top = false)
        findViewById<View>(R.id.camera_placeholder).background = StripeDrawable(
            sigapColor(DsR.color.sigap_camera_surface), sigapColor(DsR.color.sigap_camera_surface_raised), 14 * resources.displayMetrics.density,
        )
        findViewById<TextView>(R.id.camera_location_chip).setCompoundDrawablesRelativeWithIntrinsicBounds(
            SymbolDrawable(this, "gps_fixed", 14f).apply { setTint(sigapColor(DsR.color.sigap_camera_foreground)) }, null, null, null,
        )
        findViewById<TextView>(R.id.camera_count).text = getString(DsR.string.sigap_camera_count, count + 1, ReportLimits.MAX_PHOTOS)
        findViewById<View>(R.id.camera_close).setOnClickListener { finish() }
        findViewById<View>(R.id.camera_flash).setOnClickListener { flash = !flash; render() }
        findViewById<View>(R.id.camera_switch).setOnClickListener { front = !front; bindCamera() }
        findViewById<View>(R.id.camera_gallery).setOnClickListener {
            val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            if (remaining > 1) pickMany.launch(request) else pickOne.launch(request)
        }
        findViewById<View>(R.id.camera_shutter).setOnClickListener { shoot() }

        granted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) bindCamera() else if (savedInstanceState == null) permission.launch(Manifest.permission.CAMERA)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { vm.busy.collect { render() } } }
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FRONT, front)
        outState.putBoolean(KEY_FLASH, flash)
    }

    private fun render() {
        findViewById<View>(R.id.camera_placeholder).isVisible = !granted
        findViewById<View>(R.id.camera_preview).isVisible = granted
        findViewById<SigapButton>(R.id.camera_flash).setSymbol(if (flash) "flash_on" else "flash_off")
        imageCapture.flashMode = if (flash) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        val enabled = granted && !vm.busy.value
        findViewById<View>(R.id.camera_shutter).apply { isEnabled = enabled; alpha = if (enabled) 1f else 0.5f }
        findViewById<View>(R.id.camera_switch).isEnabled = granted
    }

    /** Pratinjau CameraX terikat siklus hidup Activity; kamera dilepas otomatis saat layar ditutup. */
    private fun bindCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            provider.unbindAll()
            val preview = Preview.Builder().build().also { it.surfaceProvider = findViewById<PreviewView>(R.id.camera_preview).surfaceProvider }
            val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            runCatching { provider.bindToLifecycle(this, selector, preview, imageCapture) }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun shoot() {
        val file = File(cacheDir, "capture-${System.currentTimeMillis()}.jpg")
        imageCapture.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) = vm.stageFile(file, ::done)
                override fun onError(exception: ImageCaptureException) = Unit
            },
        )
    }

    private fun done(photos: List<FormPhoto>) {
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_PHOTOS, encodePhotos(photos)))
        finish()
    }

    companion object {
        const val EXTRA_COUNT = "count"
        const val EXTRA_PHOTOS = "photos"
        private const val KEY_FRONT = "front"
        private const val KEY_FLASH = "flash"

        fun intent(context: Context, count: Int): Intent = Intent(context, CameraActivity::class.java).putExtra(EXTRA_COUNT, count)
    }
}
