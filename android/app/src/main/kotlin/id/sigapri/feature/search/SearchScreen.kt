package id.sigapri.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SearchResultKind
import id.sigapri.core.settings.AppPreferences
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.incident.CategoryChip
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.feature.home.HomeViewModel
import id.sigapri.ui.categoryLabel
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val recent: List<String> = emptyList(),
    /** null = belum ada hasil untuk kueri saat ini (sedang mencari). */
    val results: List<SearchResult>? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val users: UserBackend,
    private val prefs: AppPreferences,
    private val location: LocationProvider,
) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val results = query.debounce(DEBOUNCE).mapLatest { q ->
        q to if (q.isBlank()) emptyList() else runCatching { users.searchPlaces(q, location.current.value?.point ?: HomeViewModel.DEFAULT_CENTER) }.getOrDefault(emptyList())
    }

    // Hasil hanya dipakai bila milik kueri saat ini — tidak ada kilasan "Tidak ada hasil" selama jeda ketik.
    val state: StateFlow<SearchUiState> = combine(query, prefs.recentSearches, results) { q, recent, (forQuery, list) ->
        SearchUiState(q, recent, list.takeIf { forQuery == q })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        // Riwayat contoh dari fixture diisi sekali (mock); prod mulai kosong dan tersimpan di perangkat.
        viewModelScope.launch { runCatching { users.recentSearches() }.onSuccess { prefs.seedRecentSearches(it) } }
    }

    fun setQuery(q: String) { query.value = q }
    fun remember(q: String) = viewModelScope.launch { prefs.addRecentSearch(q) }
    fun forget(q: String) = viewModelScope.launch { prefs.removeRecentSearch(q) }

    private companion object { val DEBOUNCE = 250.milliseconds }
}

private val SearchResultKind.icon: String
    get() = when (this) {
        SearchResultKind.STREET -> "road"
        SearchResultKind.AREA -> "location_city"
        SearchResultKind.PLACE -> "place"
    }

@Composable
fun SearchRoute(
    onBack: () -> Unit,
    onPick: (SearchResult) -> Unit,
    onNearMe: () -> Unit,
    onWatchAreas: () -> Unit,
    vm: SearchViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    SearchScreen(
        state = state,
        onQuery = vm::setQuery,
        onBack = onBack,
        onPick = { vm.remember(it.name); onPick(it) },
        onRecent = vm::setQuery,
        onForget = { vm.forget(it) },
        onNearMe = onNearMe,
        onWatchAreas = onWatchAreas,
    )
}

/** Pencarian (search.jsx): riwayat terakhir, hasil yang menandai kejadian berlangsung, dan keadaan tanpa hasil. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    onQuery: (String) -> Unit,
    onBack: () -> Unit,
    onPick: (SearchResult) -> Unit,
    onRecent: (String) -> Unit,
    onForget: (String) -> Unit,
    onNearMe: () -> Unit,
    onWatchAreas: () -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = true,
) {
    val c = SigapTheme.colors
    val typing = state.query.isNotBlank()
    val placeholder = stringResource(DsR.string.sigap_search_placeholder)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autoFocus) runCatching { focus.requestFocus() } }
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.padding(horizontal = SigapDimens.space1, vertical = SigapDimens.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space1),
        ) {
            IconButton("arrow_back", stringResource(DsR.string.sigap_back), onBack, color = c.ink1)
            Row(
                Modifier
                    .weight(1f)
                    .height(SigapDimens.touchMin)
                    .clip(SigapShapes.full)
                    .background(c.white)
                    .border(SigapLayout.hairline, c.lineStrong, SigapShapes.full)
                    .padding(start = SigapLayout.searchFieldStart, end = SigapDimens.space1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
            ) {
                // Isi input 16 sp (`body-l`, CLAUDE.md); area ketuk setinggi field (48 dp).
                BasicTextField(
                    value = state.query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = SigapTheme.typography.bodyL.copy(color = c.ink1),
                    cursorBrush = SolidColor(c.navy800),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { state.results?.firstOrNull()?.let(onPick) }),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = SigapDimens.touchMin)
                        .focusRequester(focus)
                        .semantics { contentDescription = placeholder },
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth().heightIn(min = SigapDimens.touchMin), contentAlignment = Alignment.CenterStart) {
                            if (state.query.isEmpty()) {
                                Text(placeholder, style = SigapTheme.typography.bodyL, color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            inner()
                        }
                    },
                )
                if (typing) IconButton("close", stringResource(R.string.search_clear), { onQuery("") }, color = c.ink2)
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !typing -> {
                    item {
                        FlowRow(
                            Modifier.padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapLayout.gap10),
                            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
                        ) {
                            CategoryChip(selected = false, onClick = onNearMe, label = stringResource(R.string.search_near_me), icon = "my_location")
                            CategoryChip(selected = false, onClick = onWatchAreas, label = stringResource(R.string.search_watch_areas), icon = "radar")
                        }
                    }
                    if (state.recent.isNotEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.search_recent),
                                Modifier.padding(horizontal = SigapDimens.space4, vertical = SigapDimens.space2).semantics { heading() },
                                style = SigapTheme.typography.titleS,
                                color = c.ink2,
                                maxLines = 1,
                            )
                            Divider()
                        }
                        items(state.recent, key = { it }) { r ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = SigapLayout.searchRecentRow)
                                        .clickable { onRecent(r) }
                                        .padding(start = SigapDimens.space4, end = SigapDimens.space2),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(SigapLayout.searchRowGap),
                                ) {
                                    Icon("history", size = SigapLayout.icon20, tint = c.ink3)
                                    Text(r, Modifier.weight(1f), style = SigapTheme.typography.bodyL, color = c.ink1)
                                }
                                IconButton("close", stringResource(R.string.search_remove_recent, r), { onForget(r) }, color = c.ink3)
                            }
                            Divider()
                        }
                    }
                }
                state.results == null -> Unit
                state.results.isNotEmpty() -> {
                    item { Divider() }
                    items(state.results, key = { it.name }) { r -> ResultRow(r, onPick) }
                }
                else -> item {
                    Box(Modifier.padding(top = SigapDimens.space8)) {
                        EmptyState(
                            title = stringResource(R.string.search_empty_title, state.query.trim()),
                            icon = "search_off",
                            body = stringResource(R.string.search_empty_body),
                            primaryLabel = stringResource(R.string.search_pick_on_map),
                            onPrimary = onBack,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(SigapLayout.hairline).background(SigapTheme.colors.line))

@Composable
private fun ResultRow(r: SearchResult, onPick: (SearchResult) -> Unit) {
    val c = SigapTheme.colors
    val sep = stringResource(DsR.string.sigap_meta_separator)
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = SigapLayout.searchResultRow)
                .clickable { onPick(r) }
                .padding(start = SigapDimens.space4, end = SigapDimens.space2, top = SigapLayout.gap10, bottom = SigapLayout.gap10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SigapLayout.searchRowGap),
        ) {
            Box(Modifier.size(SigapLayout.searchResultIcon).clip(SigapShapes.full).background(c.paper2), contentAlignment = Alignment.Center) {
                Icon(r.kind.icon, size = SigapLayout.icon20, tint = c.ink2)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1 / 2)) {
                Text(r.name, style = SigapTheme.typography.titleS, color = c.ink1)
                Text(listOfNotNull(r.adminHierarchy, r.distanceM?.let { SigapFormat.distance(it.toDouble()) }).joinToString(sep), style = SigapTheme.typography.bodyS, color = c.ink3)
                val active = when {
                    r.activeIncidentCount == 1 && r.activeCategory != null -> stringResource(R.string.search_active_one, categoryLabel(r.activeCategory!!))
                    r.activeIncidentCount > 0 -> stringResource(R.string.search_active_many, r.activeIncidentCount)
                    else -> null
                }
                if (active != null) {
                    Row(Modifier.padding(top = SigapDimens.space1 / 2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                        Icon("warning", size = SigapLayout.icon14, tint = c.navy800)
                        Text(active, style = SigapTheme.typography.labelM, color = c.navy800)
                    }
                }
            }
            Icon("chevron_right", size = SigapLayout.signalIcon, tint = c.ink3)
        }
        Divider()
    }
}
