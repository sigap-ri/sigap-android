package id.sigapri.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import id.sigapri.R
import id.sigapri.core.data.remote.ProfileRules
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.model.UserProfile
import id.sigapri.designsystem.component.brand.Logo
import id.sigapri.designsystem.component.brand.LogoVariant
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonRow
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.forms.RadioOption
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.forms.TextField
import id.sigapri.designsystem.component.incident.OfficialBadge
import id.sigapri.designsystem.component.navigation.BottomNav
import id.sigapri.designsystem.component.navigation.ModalBottomSheetHost
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.screen.ProfileRow
import id.sigapri.designsystem.component.screen.SettingsDivider
import id.sigapri.designsystem.component.screen.SettingsGroup
import id.sigapri.designsystem.component.screen.StatCard
import id.sigapri.designsystem.component.screen.StatRow
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.navigation.Destinations
import java.time.format.DateTimeFormatter
import java.util.Locale
import id.sigapri.designsystem.R as DsR

data class ProfileUiState(
    val profile: UserProfile? = null,
    val anonDefault: Boolean = true,
    val areaCount: Int = 0,
    val areasNotifying: Boolean = true,
    val hasApplication: Boolean = false,
    val version: String = "",
    /** Tamu ("Lihat peta tanpa masuk"): tanpa data akun, Area Pantau, notifikasi, dan tombol keluar. */
    val signedIn: Boolean = true,
)

class ProfileActions(
    val onTab: (String) -> Unit = {},
    val onSaveName: (String) -> Unit = {},
    val onChangePhone: () -> Unit = {},
    val onAgency: () -> Unit = {},
    val onStartApplication: () -> Unit = {},
    val onAreas: () -> Unit = {},
    val onNotifications: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onHistory: () -> Unit = {},
    val onHelp: () -> Unit = {},
    val onRules: () -> Unit = {},
    val onPrivacyPolicy: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onDeleteAccount: () -> Unit = {},
    val onSignIn: () -> Unit = {},
)

/** Lembar terbuka di Profil. */
enum class ProfileSheet { Name, Agency, Logout, DeleteAccount }

/** "RS" dari "Rina Saraswati". */
fun initials(name: String): String = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { p ->
    (p.firstOrNull()?.take(1).orEmpty() + if (p.size > 1) p.last().take(1) else "").uppercase()
}

/** "+62 812 3456 7890" (profile.jsx) dari "+6281234567890". */
fun formatPhoneSpaced(phone: String): String {
    val d = phone.removePrefix("+62").filter { it.isDigit() }
    val parts = listOf(d.take(3), d.drop(3).take(4), d.drop(7)).filter { it.isNotEmpty() }
    return "+62 " + parts.joinToString(" ")
}

private val JOINED = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID"))

/** Profil (profile.jsx `ProfileScreen`): semua baris punya layar atau aksi. [extra] = isi khusus varian (menu debug mock). */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
    initialSheet: ProfileSheet? = null,
    message: String? = null,
    extra: @Composable () -> Unit = {},
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    var sheet by rememberSaveable { mutableStateOf(initialSheet) }
    val p = state.profile
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.statusBarsPadding()) { TopAppBar(stringResource(R.string.profile_title)) }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space6),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
            ) {
                if (!state.signedIn) GuestCard(actions.onSignIn)
                if (p != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.notePadding), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(SigapLayout.badge64).background(c.navy100, SigapShapes.full).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                            Text(initials(p.displayName), style = t.headlineL, color = c.navy800)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2)) {
                            Text(p.displayName, Modifier.semantics { heading() }, style = t.titleL, color = c.ink1)
                            Text(formatPhoneSpaced(p.phone), style = t.bodyM, color = c.ink2)
                            Text(stringResource(R.string.profile_joined, JOINED.format(p.joinedAt.atZone(id.sigapri.core.format.SigapFormat.WIB))), style = t.bodyS, color = c.ink3)
                        }
                    }
                }
                if (state.signedIn) Row(
                    Modifier.fillMaxWidth().background(c.paper2, SigapShapes.md).padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
                    horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
                ) {
                    Icon("visibility_off", size = SigapLayout.icon20, tint = c.navy800)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                        Text(stringResource(if (state.anonDefault) R.string.profile_anon_on else R.string.profile_anon_off), style = t.titleS, color = c.ink1)
                        Text(stringResource(R.string.profile_anon_body), style = t.bodyS, color = c.ink2)
                    }
                }
                if (p != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                        Text(stringResource(R.string.profile_contrib), Modifier.semantics { heading() }, style = t.titleS, color = c.ink2)
                        StatRow(gap = SigapDimens.space2) {
                            StatCard("assignment", p.stats.reportsSent.toString(), stringResource(R.string.profile_stat_reports))
                            StatCard("call_merge", p.stats.reportsMerged.toString(), stringResource(R.string.profile_stat_merged))
                            StatCard("groups", p.stats.confirmationsGiven.toString(), stringResource(R.string.profile_stat_confirm))
                        }
                        Text(stringResource(R.string.profile_contrib_note), style = t.bodyS, color = c.ink3)
                    }
                    SettingsGroup(stringResource(R.string.profile_account)) {
                        ProfileRow("badge", stringResource(R.string.profile_name), onClick = { sheet = ProfileSheet.Name }, value = p.displayName)
                        SettingsDivider()
                        ProfileRow("smartphone", stringResource(R.string.profile_phone), onClick = actions.onChangePhone, value = stringResource(R.string.profile_phone_value, formatPhoneSpaced(p.phone)))
                        SettingsDivider()
                        ProfileRow(
                            "shield_person",
                            stringResource(R.string.profile_agency),
                            onClick = { if (state.hasApplication) actions.onAgency() else sheet = ProfileSheet.Agency },
                            value = p.officer?.agency ?: stringResource(R.string.profile_agency_value),
                        )
                    }
                }
                SettingsGroup(stringResource(R.string.profile_settings)) {
                    // Area Pantau & notifikasi milik akun (dihitung server) — tamu masuk dulu.
                    if (state.signedIn) {
                        ProfileRow(
                            "radar",
                            stringResource(R.string.profile_areas),
                            onClick = actions.onAreas,
                            value = stringResource(if (state.areasNotifying) R.string.profile_areas_value_on else R.string.profile_areas_value_off, state.areaCount),
                        )
                        SettingsDivider()
                        ProfileRow("notifications", stringResource(R.string.profile_notifications), onClick = actions.onNotifications, value = stringResource(R.string.profile_notifications_value))
                        SettingsDivider()
                    }
                    ProfileRow("lock", stringResource(R.string.privacy_settings_title), onClick = actions.onPrivacy, value = stringResource(R.string.profile_privacy_value))
                    SettingsDivider()
                    ProfileRow("history", stringResource(R.string.history_title), onClick = actions.onHistory, value = stringResource(R.string.profile_history_value))
                }
                SettingsGroup(stringResource(R.string.profile_about)) {
                    ProfileRow("menu_book", stringResource(R.string.help_title), onClick = actions.onHelp, value = stringResource(R.string.profile_help_value))
                    SettingsDivider()
                    ProfileRow("gavel", stringResource(R.string.rules_title), onClick = actions.onRules, value = stringResource(R.string.profile_rules_value))
                    SettingsDivider()
                    ProfileRow("policy", stringResource(R.string.privacy_policy_title), onClick = actions.onPrivacyPolicy, value = stringResource(R.string.profile_privacy_policy_value))
                    if (state.signedIn) {
                        SettingsDivider()
                        ProfileRow("logout", stringResource(R.string.profile_logout), onClick = { sheet = ProfileSheet.Logout }, danger = true, trailing = null)
                        SettingsDivider()
                        ProfileRow("delete", stringResource(R.string.profile_delete), onClick = { sheet = ProfileSheet.DeleteAccount }, danger = true, trailing = null)
                    }
                }
                Column(Modifier.fillMaxWidth().padding(top = SigapDimens.space1), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                    Logo(variant = LogoVariant.Mark, height = SigapLayout.logoSmall)
                    Text(stringResource(R.string.profile_version, state.version), style = t.bodyS, color = c.ink3)
                }
                extra()
            }
            Box(Modifier.fillMaxWidth().background(c.white).navigationBarsPadding()) { BottomNav(active = Destinations.PROFILE, onChange = actions.onTab) }
        }
        message?.let {
            Snackbar(
                it,
                Modifier.align(Alignment.BottomCenter).zIndex(14f).navigationBarsPadding()
                    .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.snackbarAboveNav),
            )
        }
        when (sheet) {
            ProfileSheet.Name -> NameSheet(p?.displayName.orEmpty(), onDismiss = { sheet = null }, onSave = { sheet = null; actions.onSaveName(it) })
            ProfileSheet.Agency -> AgencySheet(onDismiss = { sheet = null }, onStart = { sheet = null; actions.onStartApplication() })
            ProfileSheet.Logout -> LogoutSheet(onDismiss = { sheet = null }, onConfirm = { sheet = null; actions.onSignOut() })
            ProfileSheet.DeleteAccount -> DeleteAccountSheet(onDismiss = { sheet = null }, onConfirm = { sheet = null; actions.onDeleteAccount() })
            null -> Unit
        }
    }
}

/** Profil tamu: ajakan masuk dengan copy layar Masuk (onboarding.jsx `LoginPhone`) — docs/visual-diff.md. */
@Composable
private fun GuestCard(onSignIn: () -> Unit) {
    val c = SigapTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.white, SigapShapes.lg)
            .border(SigapLayout.hairline, c.line, SigapShapes.lg)
            .padding(SigapDimens.space4),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
    ) {
        Text(stringResource(R.string.login_title), Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = c.ink1)
        Text(stringResource(R.string.login_body), style = SigapTheme.typography.bodyM, color = c.ink2)
        Text(stringResource(R.string.login_guest_note), style = SigapTheme.typography.bodyS, color = c.ink3)
        Button(stringResource(R.string.otp_submit), onClick = onSignIn, fullWidth = true)
    }
}

@Composable
private fun SheetBody(content: @Composable () -> Unit) = Column(
    Modifier
        .navigationBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(start = SigapDimens.space5, end = SigapDimens.space5, top = SigapDimens.space1, bottom = SigapDimens.space4),
    verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
) { content() }

/** Ubah nama tampilan (baris "Nama tampilan"; bukan bagian prototipe — tercatat di docs/visual-diff.md). */
@Composable
private fun BoxScope.NameSheet(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    val title = stringResource(R.string.profile_name)
    ModalBottomSheetHost(title, onDismiss) {
        SheetBody {
            Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = SigapTheme.colors.ink1)
            TextField(name, { name = it.take(ProfileRules.NAME_MAX) }, label = title)
            ButtonRow(
                secondary = { Button(stringResource(DsR.string.sigap_cancel), onClick = onDismiss, variant = ButtonVariant.Secondary) },
                primary = { Button(stringResource(R.string.profile_name_save), onClick = { onSave(name.trim()) }, fullWidth = true, enabled = name.trim().length >= ProfileRules.NAME_MIN) },
            )
        }
    }
}


/** "Ajukan akun instansi" (profile.jsx sheet `agency`). */
@Composable
private fun BoxScope.AgencySheet(onDismiss: () -> Unit, onStart: () -> Unit) {
    val c = SigapTheme.colors
    val title = stringResource(R.string.profile_agency)
    ModalBottomSheetHost(title, onDismiss) {
        SheetBody {
            OfficialBadge(stringResource(R.string.profile_agency_badge))
            Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = c.ink1)
            Text(stringResource(R.string.profile_agency_body), style = SigapTheme.typography.bodyM, color = c.ink2)
            Column(
                Modifier.fillMaxWidth().background(c.paper2, SigapShapes.md).padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
                verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
            ) {
                listOf("work" to R.string.profile_agency_req1, "mail" to R.string.profile_agency_req2, "schedule" to R.string.profile_agency_req3).forEach { (icon, text) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap10), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, size = SigapLayout.icon18, tint = c.navy800)
                        Text(stringResource(text), style = SigapTheme.typography.bodyS, color = c.ink1)
                    }
                }
            }
            Button(stringResource(R.string.profile_agency_start), onClick = onStart, size = ButtonSize.Lg, fullWidth = true)
        }
    }
}

/** "Keluar dari SIGAP RI?" (profile.jsx sheet `logout`). */
@Composable
private fun BoxScope.LogoutSheet(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val title = stringResource(R.string.profile_logout_title)
    ModalBottomSheetHost(title, onDismiss) {
        SheetBody {
            Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = SigapTheme.colors.ink1)
            Text(stringResource(R.string.profile_logout_body), style = SigapTheme.typography.bodyM, color = SigapTheme.colors.ink2)
            ButtonRow(
                secondary = { Button(stringResource(DsR.string.sigap_cancel), onClick = onDismiss, variant = ButtonVariant.Secondary) },
                primary = { Button(stringResource(R.string.profile_logout), onClick = onConfirm, fullWidth = true) },
            )
        }
    }
}

/**
 * "Hapus akun?" — bukan dari design: pola lembar konfirmasi [LogoutSheet] dengan copy baku (kebijakan Google Play,
 * docs/visual-diff.md). Tanpa OTP ulang (keputusan default docs/api.md §9).
 */
@Composable
private fun BoxScope.DeleteAccountSheet(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val title = stringResource(R.string.profile_delete_title)
    ModalBottomSheetHost(title, onDismiss) {
        SheetBody {
            Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = SigapTheme.colors.ink1)
            Text(stringResource(R.string.profile_delete_body), style = SigapTheme.typography.bodyM, color = SigapTheme.colors.ink2)
            ButtonRow(
                secondary = { Button(stringResource(DsR.string.sigap_cancel), onClick = onDismiss, variant = ButtonVariant.Secondary) },
                primary = { Button(stringResource(R.string.profile_delete), onClick = onConfirm, fullWidth = true) },
            )
        }
    }
}

// ---------------------------------------------------------------- Privasi & konten (settings.jsx PrivacySettingsScreen)

class PrivacySettingsActions(
    val onBack: () -> Unit = {},
    val onSensitive: (SensitiveMediaMode) -> Unit = {},
    val onAnon: (Boolean) -> Unit = {},
    val onWifi: (Boolean) -> Unit = {},
    val onRules: () -> Unit = {},
)

/** Copy "Foto &amp; video" disesuaikan ke foto saja (Keputusan tambahan #2); SLA moderasi 2×24 jam kerja (#1). */
@Composable
fun PrivacySettingsScreen(sensitive: SensitiveMediaMode, anon: Boolean, wifi: Boolean, actions: PrivacySettingsActions, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding()) {
        TopAppBar(stringResource(R.string.privacy_settings_title), onBack = actions.onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Text(stringResource(R.string.privacy_sensitive_title), Modifier.semantics { heading() }, style = SigapTheme.typography.titleS, color = c.ink2)
                listOf(
                    Triple(SensitiveMediaMode.HIDE, R.string.privacy_sensitive_hide, R.string.privacy_sensitive_hide_desc),
                    Triple(SensitiveMediaMode.ASK, R.string.privacy_sensitive_ask, R.string.privacy_sensitive_ask_desc),
                    Triple(SensitiveMediaMode.SHOW, R.string.privacy_sensitive_show, R.string.privacy_sensitive_show_desc),
                ).forEach { (mode, label, desc) ->
                    RadioOption(stringResource(label), selected = sensitive == mode, onSelect = { actions.onSensitive(mode) }, description = stringResource(desc))
                }
            }
            SettingsGroup(stringResource(R.string.privacy_identity), note = stringResource(R.string.privacy_identity_note)) {
                Switch(anon, actions.onAnon, label = stringResource(R.string.privacy_anon), description = stringResource(R.string.form_anon_desc))
            }
            SettingsGroup(stringResource(R.string.privacy_data), note = stringResource(R.string.privacy_data_note)) {
                Switch(wifi, actions.onWifi, label = stringResource(R.string.privacy_wifi), description = stringResource(R.string.privacy_wifi_desc))
            }
            Row(
                Modifier.fillMaxWidth().background(c.paper2, SigapShapes.md).padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
                horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
            ) {
                Icon("gavel", size = SigapLayout.icon18, tint = c.navy800)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                    Text(stringResource(R.string.privacy_moderation), style = SigapTheme.typography.titleS, color = c.ink1)
                    Text(stringResource(R.string.privacy_moderation_body), style = SigapTheme.typography.bodyS, color = c.ink2)
                    // settings.jsx: marginLeft −12 → teks tombol sejajar dengan teks isi.
                    Button(stringResource(R.string.rules_title), onClick = actions.onRules, variant = ButtonVariant.Text, trailingIcon = "chevron_right", modifier = Modifier.offset(x = -SigapDimens.space3))
                }
            }
        }
    }
}
