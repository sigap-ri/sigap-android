package id.sigapri.feature.watch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

@Composable
fun WatchAreasRoute(onTab: (String) -> Unit, onAdd: () -> Unit, onEdit: (String) -> Unit, incomingMessage: String?, onMessageShown: () -> Unit, vm: WatchAreasViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { vm.refresh() }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); seq++ } }
    LaunchedEffect(incomingMessage) {
        if (incomingMessage != null) {
            message = incomingMessage
            seq++
            onMessageShown()
        }
    }
    LaunchedEffect(seq) { if (message != null) { delay(TOAST); message = null } }
    WatchAreasScreen(
        state = state,
        actions = WatchAreasActions(onTab = onTab, onAdd = onAdd, onEdit = onEdit, onToggle = vm::toggle, onRetry = { vm.refresh() }),
        message = message,
    )
}

@Composable
fun WatchAreaEditRouteScreen(onClose: () -> Unit, onDone: (String) -> Unit, vm: WatchAreaEditViewModel = hiltViewModel()) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val others by vm.others.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(vm) { vm.done.collect { onDone(it.format(resources)) } }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); delay(TOAST); message = null } }
    val d = draft ?: return
    WatchAreaEditScreen(
        draft = d,
        others = others,
        actions = AreaEditActions(
            onCancel = onClose,
            onName = vm::setName,
            onAddress = vm::setAddress,
            onRadius = vm::setRadius,
            onPick = vm::pick,
            onDelete = vm::delete,
            onSave = vm::save,
        ),
        saving = vm.saving,
        message = message,
    )
}

private val TOAST = 3_200.milliseconds
