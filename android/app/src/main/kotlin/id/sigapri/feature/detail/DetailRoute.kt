package id.sigapri.feature.detail

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Detail yang tersambung ke [DetailViewModel] (route `DetailRoute`). */
@Composable
fun DetailRouteScreen(
    onBack: () -> Unit,
    onOpenMedia: (Int) -> Unit,
    focusComments: Boolean = false,
    categorySheet: Boolean = false,
    onWriteUpdate: () -> Unit = {},
    onRequireLogin: () -> Unit = {},
    incomingMessage: String? = null,
    onMessageShown: () -> Unit = {},
    vm: DetailViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    // Sheet "Kategori ini keliru" dari Laporan Saya dibuka sekali (tidak terbuka lagi setelah activity dibuat ulang).
    var openCategory by rememberSaveable { mutableStateOf(categorySheet) }
    LaunchedEffect(Unit) { openCategory = false }
    val context = LocalContext.current
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(vm) { vm.messages.collect { m -> message = m.format(resources); seq++ } }
    // Kembali dari "Tulis Update Resmi": tampilkan hasil & muat ulang Detail.
    LaunchedEffect(incomingMessage) {
        if (incomingMessage != null) {
            message = incomingMessage
            seq++
            vm.reloadAfterOfficerAction()
            onMessageShown()
        }
    }
    DetailScreen(
        state = state,
        focusComments = focusComments,
        initialSheet = if (openCategory) DetailSheet.Category else null,
        message = message,
        messageSeq = seq,
        actions = DetailActions(
            onBack = onBack,
            onShare = {
                state.incident?.let { i ->
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${i.title} · ${i.areaShort}")
                    runCatching { context.startActivity(Intent.createChooser(send, null)) }
                }
            },
            onOpenUrl = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } },
            onRetry = vm::retry,
            onOpenMedia = onOpenMedia,
            onDismissTip = { vm.dismissTip() },
            onSetCorroborated = { if (state.signedIn) vm.setCorroborated(it) else onRequireLogin() },
            onSetFollowing = { vm.setFollowing(it) },
            onSetHelpful = { id, on -> vm.setHelpful(id, on) },
            onPostComment = { body, anon -> if (state.signedIn) vm.postComment(body, anon) else { onRequireLogin(); false } },
            onFlag = { t, id, r, n -> vm.flag(t, id, r, n) },
            onMergeFeedback = { r, n -> vm.sendMergeFeedback(r, n) },
            onDisputeCategory = { c, n -> vm.disputeCategory(c, n) },
            onWriteUpdate = onWriteUpdate,
            onChangeStatus = { s, r -> vm.changeStatus(s, r) },
            onSplit = { ids, r -> vm.split(ids, r) },
        ),
    )
}
