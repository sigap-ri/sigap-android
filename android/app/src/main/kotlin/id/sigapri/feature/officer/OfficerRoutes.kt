package id.sigapri.feature.officer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun OfficialUpdateRouteScreen(onClose: () -> Unit, onPublished: (String) -> Unit, vm: OfficialUpdateViewModel = hiltViewModel()) {
    val incident by vm.incident.collectAsStateWithLifecycle()
    val officer by vm.officer.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    LaunchedEffect(vm) { vm.published.collect { onPublished(it.format(resources)) } }
    var error by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(vm) {
        vm.messages.collect {
            error = it.format(resources)
            kotlinx.coroutines.delay(TOAST)
            error = null
        }
    }
    val i = incident ?: return
    val o = officer ?: return
    OfficialUpdateScreen(
        incident = i,
        officer = o,
        draft = draft,
        now = vm.now,
        actions = OfficialUpdateActions(onCancel = onClose, onBody = vm::setBody, onSource = vm::setSource, onNotify = vm::setNotify, onPublish = vm::publish),
        publishing = vm.publishing,
        message = error,
    )
}

private val TOAST = 3_200.milliseconds
