package id.sigapri.feature.viewer

import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.MediaItem
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.settings.AppPreferences
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.designsystem.view.ReasonSheetFragment
import id.sigapri.designsystem.view.RoundedOutline
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.StripeDrawable
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.ui.confirmDeletePhoto
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Penampil foto (capture.jsx `PhotoViewer`). Konten sensitif tetap tertutup sampai
 * pengguna memilih menampilkannya. Foto dari server dimuat Coil; tanpa URL (varian mock) atau gagal dimuat, placeholder
 * bergaris tetap terlihat di belakangnya. "Simpan ke galeri" belum dibuat.
 * Activity + Intent extra (S3 [T1]); strip thumbnail = RecyclerView horizontal (S5 [T1]).
 */
@AndroidEntryPoint
class PhotoViewerActivity : AppCompatActivity() {
    @Inject lateinit var prefs: AppPreferences
    @Inject lateinit var flags: FeatureFlags

    private val vm: PhotoViewerViewModel by viewModels()
    private var index = 0
    private val revealed = mutableSetOf<Int>()
    private var revealAll = false
    private var state = ViewerUiState()
    private val thumbs = ThumbAdapter { index = it; render() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_viewer)
        findViewById<View>(R.id.viewer_root).padSystemBars()
        index = savedInstanceState?.getInt(KEY_INDEX) ?: vm.startIndex
        savedInstanceState?.getIntegerArrayList(KEY_REVEALED)?.let { revealed.addAll(it) }

        findViewById<View>(R.id.viewer_back).setOnClickListener { finish() }
        findViewById<View>(R.id.viewer_prev).setOnClickListener { index--; render() }
        findViewById<View>(R.id.viewer_next).setOnClickListener { index++; render() }
        findViewById<View>(R.id.viewer_reveal).setOnClickListener { revealed += index; render() }
        findViewById<View>(R.id.viewer_flag).apply { isVisible = flags.fullBackend; setOnClickListener { openFlag() } }
        findViewById<View>(R.id.viewer_delete).setOnClickListener {
            val photo = state.media.getOrNull(index) ?: return@setOnClickListener
            confirmDeletePhoto {
                vm.delete(photo.id) { ok ->
                    if (ok && state.media.none { it.id != photo.id }) finish()
                    else findViewById<View>(R.id.viewer_root).sigapSnackbar(getString(if (ok) R.string.photo_deleted else R.string.photo_delete_failed))
                }
            }
        }
        // Geser kiri/kanan untuk berpindah foto (Keputusan #34); tombol panah tetap ada untuk TalkBack & motorik halus.
        val swipe = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                val dx = e2.x - (e1?.x ?: e2.x)
                if (kotlin.math.abs(dx) < kotlin.math.abs(e2.y - (e1?.y ?: e2.y))) return false
                val next = if (dx < 0) index + 1 else index - 1
                if (next !in state.media.indices) return false
                index = next
                render()
                return true
            }
        })
        findViewById<View>(R.id.viewer_stage).setOnTouchListener { v, ev ->
            val handled = swipe.onTouchEvent(ev)
            if (ev.action == MotionEvent.ACTION_UP) v.performClick()
            handled
        }
        findViewById<RecyclerView>(R.id.viewer_thumbs).apply {
            layoutManager = LinearLayoutManager(this@PhotoViewerActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = thumbs
        }
        supportFragmentManager.setFragmentResultListener(REQ_FLAG, this) { _, r ->
            val target = state.media.getOrNull(index) ?: return@setFragmentResultListener
            vm.flag(target.id, ABUSE_ORDER[r.getInt(ReasonSheetFragment.KEY_OPTION)], r.getString(ReasonSheetFragment.KEY_NOTE)?.ifBlank { null }) { ok ->
                findViewById<View>(R.id.viewer_root).sigapSnackbar(getString(if (ok) R.string.sheet_abuse_done else R.string.action_failed))
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { prefs.sensitiveMedia.collect { revealAll = it == SensitiveMediaMode.SHOW; render() } }
                launch { vm.state.collect { state = it; render() } }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_INDEX, index)
        outState.putIntegerArrayList(KEY_REVEALED, ArrayList(revealed))
    }

    private fun openFlag() {
        if (supportFragmentManager.findFragmentByTag(REQ_FLAG) != null) return
        ReasonSheetFragment.of(
            REQ_FLAG,
            getString(R.string.sheet_abuse_title),
            getString(R.string.sheet_abuse_body),
            listOf(R.string.sheet_abuse_opt_misleading, R.string.sheet_abuse_opt_spam, R.string.sheet_abuse_opt_victim, R.string.sheet_abuse_opt_abusive, R.string.sheet_abuse_opt_other).map(::getString),
            getString(R.string.sheet_abuse_placeholder),
            getString(R.string.sheet_abuse_confirm),
            noteRequiredAt = ABUSE_ORDER.indexOf(AbuseReason.OTHER),
        ).show(supportFragmentManager, REQ_FLAG)
    }

    private fun render() {
        val items = state.media
        index = index.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        val sep = getString(DsR.string.sigap_meta_separator)
        findViewById<TextView>(R.id.viewer_position).text = if (items.isEmpty()) "" else getString(R.string.viewer_position, index + 1, items.size)
        findViewById<View>(R.id.viewer_flag).isEnabled = items.isNotEmpty()
        val item = items.getOrNull(index)
        findViewById<View>(R.id.viewer_delete).isVisible = item != null && item.id in state.own
        val hidden = item?.sensitive == true && index !in revealed && !revealAll
        val d = resources.displayMetrics.density
        findViewById<View>(R.id.viewer_stage).background = if (hidden) {
            StripeDrawable(sigapColor(DsR.color.sigap_sensitive_stripe_a), sigapColor(DsR.color.sigap_sensitive_stripe_b), resources.getDimension(DsR.dimen.sigap_layout_viewer_stripe_sensitive))
        } else {
            StripeDrawable(sigapColor(DsR.color.sigap_viewer_stripe_a), sigapColor(DsR.color.sigap_viewer_stripe_b), resources.getDimension(DsR.dimen.sigap_layout_viewer_stripe))
        }
        findViewById<View>(R.id.viewer_sensitive).isVisible = hidden
        findViewById<View>(R.id.viewer_placeholder).isVisible = !hidden && item != null
        findViewById<ImageView>(R.id.viewer_image).apply {
            val url = item?.url.takeIf { !hidden }
            if (tag != url) {
                tag = url
                load(url) // null mengosongkan gambar foto sebelumnya
            }
            contentDescription = getString(R.string.viewer_photo)
            isVisible = url != null
        }
        findViewById<View>(R.id.viewer_prev).isVisible = index > 0
        findViewById<View>(R.id.viewer_next).isVisible = index < items.lastIndex
        findViewById<TextView>(R.id.viewer_caption).apply {
            val time = item?.capturedAt?.let(SigapFormat::clock)
            val name = item?.reporterName
            val caption = if (name != null && time != null) getString(R.string.viewer_caption, name, time) else listOfNotNull(name, time).joinToString(sep)
            text = caption
            isVisible = caption.isNotEmpty()
        }
        findViewById<TextView>(R.id.viewer_incident).apply {
            text = state.incident?.let { it.title + sep + it.areaShort }
            isVisible = state.incident != null
        }
        thumbs.submit(items, index)
        if (d > 0f && items.isNotEmpty()) findViewById<RecyclerView>(R.id.viewer_thumbs).scrollToPosition(index)
    }

    /** Thumbnail bergaris; yang terpilih diberi garis 2dp warna latar depan kamera. */
    private class ThumbAdapter(private val onPick: (Int) -> Unit) : RecyclerView.Adapter<ThumbAdapter.Holder>() {
        class Holder(view: View) : RecyclerView.ViewHolder(view)
        private var items: List<MediaItem> = emptyList()
        private var selected = 0

        @android.annotation.SuppressLint("NotifyDataSetChanged")
        fun submit(list: List<MediaItem>, sel: Int) {
            items = list
            selected = sel
            notifyDataSetChanged()
        }

        override fun getItemCount() = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_viewer_thumb, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val v = holder.itemView
            val ctx = v.context
            val m = items[position]
            val res = ctx.resources
            val radius = res.getDimension(DsR.dimen.sigap_radius_sm)
            val stripes = if (m.sensitive) {
                StripeDrawable(ctx.sigapColor(DsR.color.sigap_sensitive_stripe_a), ctx.sigapColor(DsR.color.sigap_sensitive_stripe_b), res.getDimension(DsR.dimen.sigap_layout_viewer_thumb_stripe_sensitive))
            } else {
                StripeDrawable(ctx.sigapColor(DsR.color.sigap_viewer_stripe_a), ctx.sigapColor(DsR.color.sigap_viewer_stripe_b), res.getDimension(DsR.dimen.sigap_layout_viewer_thumb_stripe))
            }
            val border = GradientDrawable().apply {
                cornerRadius = radius
                setStroke(res.getDimensionPixelSize(DsR.dimen.sigap_layout_viewer_thumb_border), if (position == selected) ctx.sigapColor(DsR.color.sigap_camera_foreground) else android.graphics.Color.TRANSPARENT)
            }
            v.background = LayerDrawable(arrayOf(stripes, border))
            v.clipToOutline = true
            v.outlineProvider = RoundedOutline(radius)
            v.findViewById<SigapIconView>(R.id.thumb_icon).icon = if (m.sensitive) "visibility_off" else "image"
            v.findViewById<ImageView>(R.id.thumb_image).load(m.thumbUrl.takeIf { !m.sensitive })
            v.contentDescription = ctx.getString(R.string.viewer_item, position + 1)
            v.setOnClickListener { onPick(holder.bindingAdapterPosition) }
        }
    }

    companion object {
        private const val KEY_INDEX = "index"
        private const val KEY_REVEALED = "revealed"
        private const val REQ_FLAG = "flag"
        private val ABUSE_ORDER = listOf(AbuseReason.MISLEADING, AbuseReason.SPAM, AbuseReason.VICTIM_FACE_OR_CHILD, AbuseReason.ABUSIVE, AbuseReason.OTHER)

        fun intent(context: Context, incidentId: String, index: Int): Intent = Intent(context, PhotoViewerActivity::class.java)
            .putExtra(PhotoViewerViewModel.ARG_ID, incidentId)
            .putExtra(PhotoViewerViewModel.ARG_INDEX, index)
    }
}
