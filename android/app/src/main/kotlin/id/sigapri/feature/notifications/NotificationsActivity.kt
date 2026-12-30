package id.sigapri.feature.notifications

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AppNotification
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.designsystem.view.applySymbols
import id.sigapri.designsystem.view.bindNotification
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import id.sigapri.core.settings.FeatureFlags
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.time.LocalDate
import id.sigapri.designsystem.R as DsR

/**
 * Notifikasi (notifications.jsx): dikelompokkan per hari, ketuk = tandai dibaca
 * lalu buka kejadian / sheet "Masih terjadi?" di Beranda. Option menu = tandai semua dibaca + pengaturan (S6 [T1]).
 * Daftar = RecyclerView multi-tipe (S5).
 */
@AndroidEntryPoint
class NotificationsActivity : AppCompatActivity() {
    @Inject lateinit var flags: FeatureFlags
    private val vm: NotificationsViewModel by viewModels()
    private val adapter = NotifAdapter(onOpen = { vm.open(it) }, onAreas = { areas() })

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)
        findViewById<View>(R.id.notifs_root).padSystemBars()
        val toolbar = findViewById<MaterialToolbar>(R.id.notifs_toolbar)
        toolbar.setSigapNavigation { finish() }
        toolbar.inflateMenu(R.menu.menu_notifications)
        toolbar.menu.applySymbols(this, mapOf(R.id.action_mark_all to "done_all", R.id.action_settings to "settings"))
        toolbar.menu.findItem(R.id.action_settings).isVisible = flags.fullBackend
        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_mark_all -> vm.markAllRead()
                R.id.action_settings -> startActivity(Screens.notifSettings(this))
            }
            true
        }
        findViewById<RecyclerView>(R.id.notifs_list).apply {
            layoutManager = LinearLayoutManager(this@NotificationsActivity)
            adapter = this@NotificationsActivity.adapter
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.messages.collect { findViewById<View>(R.id.notifs_root).sigapSnackbar(it.format(resources)) } }
                launch {
                    vm.open.collect { t ->
                        when (t) {
                            is NotificationTarget.Incident -> startActivity(Screens.incident(this@NotificationsActivity, t.id))
                            is NotificationTarget.StillHappening -> { startActivity(Screens.stillHappening(this@NotificationsActivity, t.incidentId, t.reporter)); finish() }
                        }
                    }
                }
            }
        }
    }

    private fun areas() {
        startActivity(Screens.tab(this, SigapNav.WATCH))
        finish()
    }

    private fun render(s: NotificationsUiState) {
        findViewById<MaterialToolbar>(R.id.notifs_toolbar).menu.findItem(R.id.action_mark_all)?.isVisible = s.items.isNotEmpty()
        val error = s.failed && s.items.isEmpty()
        val empty = !s.loading && !s.failed && s.items.isEmpty()
        findViewById<View>(R.id.notifs_list).isVisible = s.items.isNotEmpty()
        findViewById<View>(R.id.notifs_empty).isVisible = error || empty
        val state = findViewById<EmptyStateView>(R.id.notifs_empty_state)
        if (error) {
            state.bind(title = getString(R.string.notifs_error_title), error = true, primaryLabel = getString(DsR.string.sigap_retry), onPrimary = { vm.refresh() })
        } else if (empty) {
            state.bind(
                title = getString(R.string.notifs_empty_title),
                icon = "notifications_off",
                body = getString(R.string.notifs_empty_body),
                primaryLabel = getString(R.string.notifs_empty_action),
                onPrimary = ::areas,
            )
        }
        findViewById<InfoNoteView>(R.id.notifs_empty_quiet).apply {
            val quiet = s.settings?.takeIf { it.quietEnabled && empty }
            isVisible = quiet != null
            if (quiet != null) bind("bedtime", getString(R.string.notifs_empty_quiet, quiet.quietFrom.replace(':', '.'), quiet.quietTo.replace(':', '.')))
        }
        val today = s.now.atZone(SigapFormat.WIB).toLocalDate()
        val groups = s.items.sortedByDescending { it.createdAt }.groupBy { it.createdAt.atZone(SigapFormat.WIB).toLocalDate() }
        adapter.now = s.now
        adapter.submitList(
            buildList {
                if (s.items.isNotEmpty()) add(NotifRow.Banner)
                groups.forEach { (day, list) ->
                    add(NotifRow.Day(groupTitle(day, today)))
                    list.forEachIndexed { i, n -> add(NotifRow.Item(n, last = i == list.lastIndex)) }
                }
            },
        )
    }

    private fun groupTitle(day: LocalDate, today: LocalDate): String = when (day) {
        today -> getString(R.string.notifs_today)
        today.minusDays(1) -> getString(R.string.notifs_yesterday)
        else -> SigapFormat.day(day.atStartOfDay(SigapFormat.WIB).toInstant())
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, NotificationsActivity::class.java)
    }
}

/** Baris daftar notifikasi. */
sealed interface NotifRow {
    data object Banner : NotifRow
    data class Day(val title: String) : NotifRow
    data class Item(val n: AppNotification, val last: Boolean) : NotifRow
}

/** Adapter multi-tipe notifikasi (S5 [T1]). */
class NotifAdapter(private val onOpen: (AppNotification) -> Unit, private val onAreas: () -> Unit) : ListAdapter<NotifRow, NotifAdapter.Holder>(DIFF) {
    class Holder(view: View) : RecyclerView.ViewHolder(view)
    var now: java.time.Instant = java.time.Instant.now()

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        NotifRow.Banner -> R.layout.item_notifs_banner
        is NotifRow.Day -> R.layout.item_day_head
        is NotifRow.Item -> R.layout.item_notification
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(LayoutInflater.from(parent.context).inflate(viewType, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val v = holder.itemView
        when (val row = getItem(position)) {
            NotifRow.Banner -> v.findViewById<View>(R.id.notifs_banner_action).setOnClickListener { onAreas() }
            is NotifRow.Day -> v.findViewById<TextView>(R.id.day_title).text = row.title
            is NotifRow.Item -> {
                val n = row.n
                v.findViewById<View>(DsR.id.sigap_notif).bindNotification(
                    title = n.title,
                    category = n.category?.key,
                    status = n.status?.key ?: StatusKey.Active,
                    icon = n.icon ?: "notifications",
                    body = n.body,
                    time = SigapFormat.dayClock(n.createdAt, now),
                    context = n.context,
                    agency = n.agency,
                    unread = !n.read,
                    onClick = { onOpen(n) },
                )
                v.findViewById<View>(R.id.notif_divider).layoutParams = (v.findViewById<View>(R.id.notif_divider).layoutParams as ViewGroup.MarginLayoutParams).apply {
                    marginStart = if (row.last) 0 else v.resources.getDimensionPixelSize(DsR.dimen.sigap_layout_sheet_divider_inset)
                }
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<NotifRow>() {
            override fun areItemsTheSame(a: NotifRow, b: NotifRow) = when {
                a is NotifRow.Item && b is NotifRow.Item -> a.n.id == b.n.id
                a is NotifRow.Day && b is NotifRow.Day -> a.title == b.title
                else -> a::class == b::class
            }
            override fun areContentsTheSame(a: NotifRow, b: NotifRow) = a == b
        }
    }
}
