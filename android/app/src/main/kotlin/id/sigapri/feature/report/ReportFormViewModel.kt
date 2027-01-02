package id.sigapri.feature.report

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.data.repository.ReportDraft
import id.sigapri.core.data.repository.ReportLimits
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.location.PlaceName
import id.sigapri.core.location.PlaceResolver
import id.sigapri.core.location.UserLocation
import id.sigapri.core.media.PhotoStaging
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.InstantSerializer
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.SigapJson
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.settings.ReportDefaults
import id.sigapri.designsystem.model.LOCATION_PICKER_MAX_SHIFT_M
import id.sigapri.designsystem.model.LocationPickerMode
import id.sigapri.feature.home.HomeViewModel
import java.time.Instant
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** Satu foto draf yang sudah diproses (EXIF terbuang) di `outbox-photos/`. */
@Serializable
data class FormPhoto(val path: String, val bytes: Long, @Serializable(InstantSerializer::class) val capturedAt: Instant)

/**
 * Isi form yang bertahan saat proses mati (SavedStateHandle). [pin] null = di lokasi pengguna. [anonymous] dan
 * [wifiOnly] null = mengikuti pengaturan Privasi & konten (Keputusan tambahan #8).
 */
@Serializable
data class FormDraft(
    /** Kategori awal Banjir seperti prototipe (`startCategory = 'flood'`, Q-T5-2). */
    val category: Category = Category.FLOOD,
    val subtype: OtherSubtype? = null,
    val text: String = "",
    val pin: GeoPoint? = null,
    val photos: List<FormPhoto> = emptyList(),
    val anonymous: Boolean? = null,
    val wifiOnly: Boolean? = null,
)

data class ReportFormUiState(
    val now: Instant,
    val draft: FormDraft = FormDraft(),
    val user: UserLocation? = null,
    val online: Boolean = true,
    val lastSync: Instant? = null,
    /** Alamat titik laporan (geocode, hanya saat online). */
    val place: PlaceName? = null,
    /** Titik tengah peta pada mode tanpa lokasi. */
    val manualCenter: GeoPoint = HomeViewModel.DEFAULT_CENTER,
    val anonymous: Boolean = true,
    val wifiOnly: Boolean = true,
    val submitting: Boolean = false,
) {
    val mode: LocationPickerMode
        get() = when {
            // sigap-be menolak laporan dengan akurasi GPS > 100 m, jadi titiknya dipilih sendiri di peta.
            user == null || (user.accuracyM ?: 0) > ReportLimits.MAX_ACCURACY_M -> LocationPickerMode.Manual
            !online -> LocationPickerMode.Offline
            else -> LocationPickerMode.Gps
        }

    /** Titik yang dikirim: offline → GPS HP; tanpa lokasi → tengah peta; selain itu pin (≤ 150 m) atau lokasi pengguna. */
    val reportPoint: GeoPoint
        get() = when (mode) {
            LocationPickerMode.Offline -> user!!.point
            LocationPickerMode.Manual -> manualCenter
            LocationPickerMode.Gps -> draft.pin?.let { Geo.clamp(user!!.point, it, MAX_SHIFT_M) } ?: user!!.point
        }

    /** Jarak pin dari lokasi pengguna (0 saat offline / tanpa lokasi). */
    val pinShiftM: Int
        get() = if (mode == LocationPickerMode.Gps && draft.pin != null) {
            Geo.distanceM(user!!.point, reportPoint).roundToInt().coerceIn(0, LOCATION_PICKER_MAX_SHIFT_M)
        } else {
            0
        }

    /** "Kirim Laporan" nonaktif hanya bila Lainnya tanpa subtipe (report-form.jsx). */
    val canSubmit: Boolean get() = !submitting && (draft.category != Category.OTHER || draft.subtype != null)
    val canAddPhoto: Boolean get() = draft.photos.size < ReportLimits.MAX_PHOTOS
    val photoBytes: Long get() = draft.photos.sumOf { it.bytes }

    companion object {
        const val MAX_SHIFT_M = LOCATION_PICKER_MAX_SHIFT_M.toDouble()
    }
}

sealed interface FormEvent {
    /** Laporan sudah di outbox — buka "Laporan tersimpan". */
    data class Saved(val reportId: String) : FormEvent
}

/**
 * Form Lapor. Urutan "Kirim Laporan" (CLAUDE.md » Offline-first): [ReportRepository.submit] menulis outbox Room dan
 * menjadwalkan pengiriman → id disimpan di [SavedStateHandle] → "Laporan tersimpan". Tanpa sheet "Ada laporan serupa":
 * penggabungan otomatis oleh server (Keputusan tambahan #22, 2026-10-11).
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class ReportFormViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val reports: ReportRepository,
    incidents: IncidentRepository,
    private val location: LocationProvider,
    private val places: PlaceResolver,
    private val staging: PhotoStaging,
    prefs: ReportDefaults,
    private val connectivity: ConnectivityStatus,
    private val clock: SigapClock,
) : ViewModel() {

    private val draft = MutableStateFlow(savedState.get<String>(KEY_DRAFT)?.let { decodeOrNull(it, FormDraft.serializer()) } ?: FormDraft())
    private val manualCenter = MutableStateFlow(savedState.get<DoubleArray>(KEY_MANUAL)?.let { GeoPoint(it[0], it[1]) })
    private val submitting = MutableStateFlow(false)
    private val place = MutableStateFlow<PlaceName?>(null)
    private val lastSync = incidents.observeLastSync().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val anonDefault = prefs.anonDefault.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    private val wifiDefault = prefs.wifiOnlyMedia.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _events = Channel<FormEvent>(Channel.BUFFERED)
    val events: Flow<FormEvent> = _events.receiveAsFlow()

    val state: StateFlow<ReportFormUiState> = combine(
        combine(draft, location.current, connectivity.isOnline, lastSync, place) { d, u, o, s, p -> Base(d, u, o, s, p) },
        combine(manualCenter, anonDefault, wifiDefault, submitting) { m, a, w, sub -> Extra(m, a, w, sub) },
    ) { b, e -> build(b, e) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), snapshot())

    private data class Base(val draft: FormDraft, val user: UserLocation?, val online: Boolean, val lastSync: Instant?, val place: PlaceName?)
    private data class Extra(val manual: GeoPoint?, val anon: Boolean, val wifi: Boolean, val submitting: Boolean)

    private fun build(b: Base, e: Extra) = ReportFormUiState(
        now = clock.now(),
        draft = b.draft,
        user = b.user,
        online = b.online,
        lastSync = b.lastSync,
        place = b.place,
        manualCenter = e.manual ?: b.user?.point ?: HomeViewModel.DEFAULT_CENTER,
        anonymous = b.draft.anonymous ?: e.anon,
        wifiOnly = b.draft.wifiOnly ?: e.wifi,
        submitting = e.submitting,
    )

    /** Keadaan terkini tanpa menunggu kolektor UI (dipakai aksi & uji). */
    fun snapshot(): ReportFormUiState = build(
        Base(draft.value, location.current.value, connectivity.isOnline.value, lastSync.value, place.value),
        Extra(manualCenter.value, anonDefault.value, wifiDefault.value, submitting.value),
    )

    init {
        viewModelScope.launch { location.refresh() }
        // Proses mati setelah laporan tersimpan tetapi sebelum pindah layar: selesaikan navigasinya.
        val submitted = savedState.get<String>(KEY_SUBMITTED)
        if (submitted != null) _events.trySend(FormEvent.Saved(submitted))
        // Alamat titik laporan — hanya saat online (offline: "Alamat dilengkapi otomatis saat laporan terkirim").
        viewModelScope.launch {
            combine(draft, location.current, connectivity.isOnline, manualCenter) { _, _, online, _ -> online }
                .map { online -> if (online) snapshot().reportPoint else null }
                .distinctUntilChanged()
                .debounce(GEOCODE_DEBOUNCE)
                .collectLatest { p -> place.value = p?.let { runCatching { places.placeAt(it) }.getOrNull() } }
        }
    }

    private fun update(change: (FormDraft) -> FormDraft) {
        val d = change(draft.value)
        draft.value = d
        savedState[KEY_DRAFT] = SigapJson.encodeToString(FormDraft.serializer(), d)
    }

    fun selectCategory(c: Category) = update { it.copy(category = c, subtype = null) }
    fun selectSubtype(s: OtherSubtype) = update { it.copy(subtype = s) }
    fun setText(t: String) = update { it.copy(text = t.take(MAX_TEXT)) }
    fun setAnonymous(on: Boolean) = update { it.copy(anonymous = on) }
    fun setWifiOnly(on: Boolean) = update { it.copy(wifiOnly = on) }

    /** Geser pin — dibatasi 150 m dari lokasi pengguna (haversine). Diabaikan saat offline / tanpa lokasi. */
    fun movePin(target: GeoPoint) {
        val s = snapshot()
        if (s.mode != LocationPickerMode.Gps) return
        update { it.copy(pin = Geo.clamp(s.user!!.point, target, ReportFormUiState.MAX_SHIFT_M)) }
    }

    fun recenter() = update { it.copy(pin = null) }

    fun moveManualCenter(p: GeoPoint) {
        manualCenter.value = p
        savedState[KEY_MANUAL] = doubleArrayOf(p.lat, p.lng)
    }

    /** Foto dari kamera/galeri (sudah diproses). Lebih dari 3 → sisanya dibuang dari penyimpanan. */
    fun addPhotos(photos: List<FormPhoto>) {
        val room = ReportLimits.MAX_PHOTOS - draft.value.photos.size
        val rejected = photos.drop(room.coerceAtLeast(0))
        if (rejected.isNotEmpty()) viewModelScope.launch { staging.discard(rejected.map { it.path }) }
        if (room > 0) update { it.copy(photos = it.photos + photos.take(room)) }
    }

    fun removePhoto(photo: FormPhoto) {
        update { it.copy(photos = it.photos - photo) }
        viewModelScope.launch { staging.discard(listOf(photo.path)) }
    }

    /** Form ditutup tanpa mengirim: foto draf dihapus dari penyimpanan. */
    fun discardDraft() {
        if (savedState.get<String>(KEY_SUBMITTED) != null) return
        val paths = draft.value.photos.map { it.path }
        if (paths.isNotEmpty()) viewModelScope.launch { staging.discard(paths) }
    }

    fun submit() {
        val s = snapshot()
        if (!s.canSubmit || savedState.get<String>(KEY_SUBMITTED) != null) return
        submitting.value = true
        viewModelScope.launch {
            val id = reports.submit(
                ReportDraft(
                    category = s.draft.category,
                    subtype = s.draft.subtype.takeIf { s.draft.category == Category.OTHER },
                    text = s.draft.text,
                    location = s.reportPoint,
                    accuracyM = if (s.mode == LocationPickerMode.Manual) null else s.user?.accuracyM,
                    pinShiftM = s.pinShiftM,
                    anonymous = s.anonymous,
                    wifiOnlyMedia = s.wifiOnly,
                    photoPaths = s.draft.photos.map { it.path },
                    placeStreet = s.place?.street.takeIf { s.online },
                    placeArea = s.place?.area.takeIf { s.online },
                ),
            )
            savedState[KEY_SUBMITTED] = id
            _events.send(FormEvent.Saved(id))
            submitting.value = false
        }
    }

    private fun <T> decodeOrNull(json: String, serializer: kotlinx.serialization.KSerializer<T>): T? =
        runCatching { SigapJson.decodeFromString(serializer, json) }.getOrNull()

    companion object {
        const val KEY_DRAFT = "report_draft"
        const val KEY_SUBMITTED = "report_submitted"
        const val KEY_MANUAL = "report_manual_center"

        /** Panjang isi laporan (TextArea `maxLength` bawaan 500). */
        const val MAX_TEXT = 500
        private val GEOCODE_DEBOUNCE = 400.milliseconds

        /** Daftar [FormPhoto] sebagai JSON (hasil kamera → form). */
        val PhotoListSerializer = ListSerializer(FormPhoto.serializer())
    }
}
