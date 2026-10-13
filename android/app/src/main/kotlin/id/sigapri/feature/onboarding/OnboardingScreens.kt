package id.sigapri.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import id.sigapri.R
import id.sigapri.content.OnboardingPage
import id.sigapri.designsystem.component.brand.Logo
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.forms.OtpInput
import id.sigapri.designsystem.component.forms.PhoneField
import id.sigapri.designsystem.component.incident.IncidentCard
import id.sigapri.designsystem.component.incident.OfficialBadge
import id.sigapri.designsystem.component.navigation.PageDots
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.screen.DocPoint
import id.sigapri.designsystem.component.screen.IconBadge
import id.sigapri.designsystem.component.screen.IconList
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.component.screen.MiniReport
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

// ---------------------------------------------------------------- Onboarding (onboarding.jsx)

/** Tiga halaman pengenalan: Lewati → masuk; Lanjut / Mulai. */
@Composable
fun OnboardingScreen(page: Int, content: OnboardingPage, onNext: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    val last = page == ONBOARDING_PAGES - 1
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = SigapLayout.headerHeight).padding(start = SigapDimens.space4, end = SigapDimens.space1),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Logo(height = SigapLayout.logoSmall)
            if (!last) Button(stringResource(R.string.onboarding_skip), onClick = onSkip, variant = ButtonVariant.Text)
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space2),
            verticalArrangement = Arrangement.spacedBy(SigapLayout.gap28),
        ) {
            OnboardVisual(page)
            Column(Modifier.padding(horizontal = SigapDimens.space2), verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10)) {
                Text(content.title, Modifier.semantics { heading() }, style = SigapTheme.typography.headlineL, color = c.ink1)
                Text(content.body, style = SigapTheme.typography.bodyL, color = c.ink2)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapDimens.space4, bottom = SigapDimens.space6),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PageDots(count = ONBOARDING_PAGES, index = page)
            Button(
                stringResource(if (last) R.string.onboarding_start else R.string.onboarding_next),
                onClick = onNext,
                size = ButtonSize.Lg,
                trailingIcon = if (last) null else "arrow_forward",
            )
        }
    }
}

const val ONBOARDING_PAGES = 3

/**
 * Ilustrasi panel onboarding (onboarding.jsx `OnboardVisual`). Kartu ilustrasi memakai border, bukan bayangan.
 * Panel diperlakukan sebagai GAMBAR: tidak ikut skala font (seperti ikon) dan tidak dibacakan TalkBack — judul dan isi
 * halaman di bawahnya yang membawa informasi (docs/visual-diff.md).
 */
@Composable
private fun OnboardVisual(page: Int) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
        Box(Modifier.clearAndSetSemantics { }) { OnboardPanel(page) }
    }
}

@Composable
private fun OnboardPanel(page: Int) {
    val c = SigapTheme.colors
    val panel = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = SigapLayout.onboardingPanel)
        .background(c.paper2, RoundedCornerShape(SigapLayout.onboardingPanelRadius))
        .padding(vertical = SigapDimens.space4)
    when (page) {
        0 -> Column(panel, verticalArrangement = Arrangement.spacedBy(SigapDimens.space3, Alignment.CenterVertically)) {
            MiniReport(stringResource(R.string.onboarding_v0_a_initials), stringResource(R.string.onboarding_v0_a), Modifier.padding(start = SigapDimens.space5, end = SigapDimens.space5))
            MiniReport(
                stringResource(R.string.onboarding_v0_b_initials),
                stringResource(R.string.onboarding_v0_b),
                Modifier.align(Alignment.End).padding(start = SigapDimens.space5, end = SigapDimens.space5),
            )
            MiniReport(stringResource(R.string.onboarding_v0_c_initials), stringResource(R.string.onboarding_v0_c), Modifier.padding(start = SigapLayout.onboardingIndent, end = SigapDimens.space5))
            Row(
                Modifier.align(Alignment.CenterHorizontally).padding(top = SigapDimens.space1, start = SigapDimens.space4, end = SigapDimens.space4),
                horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon("schedule_send", size = SigapLayout.icon16, tint = c.navy800)
                Text(stringResource(R.string.onboarding_v0_note), style = SigapTheme.typography.labelM, color = c.ink2)
            }
        }
        1 -> Column(panel.padding(horizontal = SigapDimens.space4), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SigapDimens.space2, Alignment.CenterVertically)) {
            Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                MiniReport(stringResource(R.string.onboarding_v0_a_initials), stringResource(R.string.onboarding_v1_a))
                MiniReport(stringResource(R.string.onboarding_v0_b_initials), stringResource(R.string.onboarding_v1_b))
            }
            MiniReport(stringResource(R.string.onboarding_v0_c_initials), stringResource(R.string.onboarding_v0_c))
            Icon("south", size = SigapDimens.space6, tint = c.navy800)
            Box(
                Modifier
                    .widthIn(max = SigapLayout.onboardingCard)
                    .fillMaxWidth()
                    .background(c.white, SigapShapes.lg)
                    .border(SigapLayout.hairline, c.line, SigapShapes.lg),
            ) {
                IncidentCard(
                    category = CategoryKey.Flood,
                    title = stringResource(R.string.onboarding_v1_card),
                    status = StatusKey.Active,
                    subtitle = stringResource(R.string.onboarding_v1_card_sub),
                    reports = ONBOARDING_REPORTS,
                )
            }
        }
        else -> Column(panel.padding(horizontal = SigapDimens.space6), verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10, Alignment.CenterVertically)) {
            OnboardCard(stringResource(R.string.onboarding_v2_official)) { OfficialBadge(stringResource(R.string.onboarding_v2_agency)) }
            OnboardCard(stringResource(R.string.onboarding_v2_citizen)) {
                Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6), verticalAlignment = Alignment.CenterVertically) {
                    Icon("groups", size = SigapLayout.icon18, tint = c.navy800)
                    Text(stringResource(R.string.onboarding_v2_confirm), style = SigapTheme.typography.labelM, color = c.ink1)
                }
            }
        }
    }
}

private const val ONBOARDING_REPORTS = 23

@Composable
private fun OnboardCard(caption: String, head: @Composable () -> Unit) {
    val c = SigapTheme.colors
    val shape = RoundedCornerShape(SigapLayout.radius14)
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.white, shape)
            .border(SigapLayout.hairline, c.line, shape)
            .padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
        verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6),
    ) {
        head()
        Text(caption, style = SigapTheme.typography.bodyS, color = c.ink2)
    }
}

// ---------------------------------------------------------------- Masuk (onboarding.jsx LoginPhone)

/** Masuk dengan nomor HP (+62 tetap). [error] = pesan bila kirim kode gagal. */
@Composable
fun LoginPhoneScreen(
    digits: String,
    onDigits: (String) -> Unit,
    onSend: () -> Unit,
    onGuest: () -> Unit,
    onTerms: () -> Unit,
    onPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
    sending: Boolean = false,
    error: String? = null,
) {
    val c = SigapTheme.colors
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapDimens.space10),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space6),
        ) {
            Logo(height = SigapLayout.logoLarge, tagline = true)
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Text(stringResource(R.string.login_title), Modifier.semantics { heading() }, style = SigapTheme.typography.headlineL, color = c.ink1)
                Text(stringResource(R.string.login_body), style = SigapTheme.typography.bodyM, color = c.ink2)
            }
            PhoneField(digits, onDigits, helper = stringResource(R.string.login_helper), error = error)
            Button(
                stringResource(R.string.login_send),
                onClick = onSend,
                size = ButtonSize.Lg,
                fullWidth = true,
                enabled = !sending && digits.trimStart('0').length >= MIN_PHONE_DIGITS,
            )
            InfoNote(
                "map",
                stringResource(R.string.login_guest_note),
                contentPadding = PaddingValues(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapDimens.space2, bottom = SigapDimens.space6),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space1),
        ) {
            Button(stringResource(R.string.login_guest), onClick = onGuest, variant = ButtonVariant.Text)
            val terms = stringResource(R.string.login_terms_link)
            val privacy = stringResource(R.string.login_privacy_link)
            val links = TextLinkStyles(SpanStyle(color = c.navy800, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline))
            Text(
                buildAnnotatedString {
                    append(stringResource(R.string.login_agree_lead) + " ")
                    withLink(LinkAnnotation.Clickable("terms", links) { onTerms() }) { append(terms) }
                    append(" " + stringResource(R.string.login_agree_and) + " ")
                    withLink(LinkAnnotation.Clickable("privacy", links) { onPrivacy() }) { append(privacy) }
                    append(".")
                },
                style = SigapTheme.typography.bodyS,
                color = c.ink3,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Nomor HP minimal 9 digit tanpa 0 di depan (onboarding.jsx `ok`). */
const val MIN_PHONE_DIGITS = 9

/** "+62 812-3456-7890" dari digit tanpa 0 di depan. */
fun formatPhone(digits: String): String {
    val d = digits.trimStart('0')
    val parts = listOf(d.take(3), d.drop(3).take(4), d.drop(7)).filter { it.isNotEmpty() }
    return "+62 " + parts.joinToString("-")
}

// ---------------------------------------------------------------- Kode OTP (onboarding.jsx LoginOtp)

/**
 * Masukkan kode 6 digit. [attemptsLeft] tidak null = kode salah ("Kode salah. Sisa N percobaan."). [resendIn] detik
 * sampai kirim ulang; 0 = tombol kirim ulang SMS / WhatsApp. [hint] = petunjuk khusus varian mock.
 */
@Composable
fun LoginOtpScreen(
    phone: String,
    code: String,
    onCode: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    onResendSms: () -> Unit,
    onResendWhatsApp: () -> Unit,
    modifier: Modifier = Modifier,
    attemptsLeft: Int? = null,
    resendIn: Int = 0,
    busy: Boolean = false,
    error: String? = null,
    hint: String? = null,
) {
    val c = SigapTheme.colors
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
        TopAppBar("", onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Text(stringResource(R.string.otp_title), Modifier.semantics { heading() }, style = SigapTheme.typography.headlineL, color = c.ink1)
                Text(
                    buildAnnotatedString {
                        append(stringResource(R.string.otp_body_lead) + " ")
                        // Spasi tak terputus: nomor tidak terbelah di antara "+62" dan sisanya.
                        withStyle(SpanStyle(color = c.ink1, fontWeight = FontWeight.Bold)) { append(phone.replace(' ', '\u00A0')) }
                        append(".")
                    },
                    style = SigapTheme.typography.bodyM,
                    color = c.ink2,
                )
                Box(Modifier.offset(x = -SigapDimens.space3)) {
                    Button(stringResource(R.string.otp_change_number), onClick = onBack, variant = ButtonVariant.Text)
                }
            }
            OtpInput(code, onCode, error = attemptsLeft != null, enabled = !busy && attemptsLeft != 0, onComplete = { onConfirm() })
            when {
                attemptsLeft != null -> Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6), verticalAlignment = Alignment.CenterVertically) {
                    Icon("error", size = SigapLayout.icon16, filled = true, tint = c.error)
                    Text(stringResource(R.string.otp_wrong, attemptsLeft), style = SigapTheme.typography.labelM, color = c.error)
                }
                error != null -> Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6), verticalAlignment = Alignment.CenterVertically) {
                    Icon("error", size = SigapLayout.icon16, filled = true, tint = c.error)
                    Text(error, style = SigapTheme.typography.labelM, color = c.error)
                }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6), verticalAlignment = Alignment.CenterVertically) {
                    Icon("sms", size = SigapLayout.icon16, tint = c.ink3)
                    Text(stringResource(R.string.otp_autofill), style = SigapTheme.typography.bodyS, color = c.ink3)
                }
            }
            if (resendIn > 0) {
                Text(stringResource(R.string.otp_resend_in, resendIn / 60, resendIn % 60), style = SigapTheme.typography.bodyM, color = c.ink2)
            } else {
                Column(Modifier.offset(x = -SigapDimens.space3)) {
                    Button(stringResource(R.string.otp_resend_sms), onClick = onResendSms, variant = ButtonVariant.Text, icon = "sms")
                    Button(stringResource(R.string.otp_resend_whatsapp), onClick = onResendWhatsApp, variant = ButtonVariant.Text, icon = "chat")
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapDimens.space3, bottom = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space2),
        ) {
            Button(
                stringResource(R.string.otp_submit),
                onClick = onConfirm,
                size = ButtonSize.Lg,
                fullWidth = true,
                enabled = !busy && attemptsLeft != 0 && code.length == OTP_LENGTH,
            )
            if (hint != null) {
                Text(hint, Modifier.fillMaxWidth(), style = SigapTheme.typography.bodyS, color = c.ink3, textAlign = TextAlign.Center)
            }
        }
    }
}

const val OTP_LENGTH = 6

// ---------------------------------------------------------------- Izin (permissions.jsx)

enum class PermissionKind { Location, Camera }

/**
 * Penjelasan sebelum dialog izin sistem (permissions.jsx `PermissionScreen`). [step] null = di luar onboarding (label
 * "Langkah N dari 2" tidak tampil). "Lanjutkan" → dialog sistem Android; "Nanti saja" → lanjut tanpa meminta.
 */
@Composable
fun PermissionScreen(kind: PermissionKind, onContinue: () -> Unit, onLater: () -> Unit, modifier: Modifier = Modifier, step: Int? = null) {
    val c = SigapTheme.colors
    val loc = kind == PermissionKind.Location
    val points = if (loc) {
        listOf(
            Triple("schedule", R.string.perm_loc_p1, R.string.perm_loc_p1_body),
            Triple("visibility_off", R.string.perm_loc_p2, R.string.perm_loc_p2_body),
            Triple("settings", R.string.perm_loc_p3, R.string.perm_loc_p3_body),
        )
    } else {
        listOf(
            Triple("touch_app", R.string.perm_cam_p1, R.string.perm_cam_p1_body),
            Triple("send", R.string.perm_cam_p2, R.string.perm_cam_p2_body),
            Triple("image", R.string.perm_cam_p3, R.string.perm_cam_p3_body),
        )
    }
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapDimens.space8, bottom = SigapDimens.space4),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
        ) {
            if (step != null) Text(stringResource(R.string.perm_step, step, PERMISSION_STEPS), style = SigapTheme.typography.labelM, color = c.ink3)
            IconBadge(if (loc) "location_on" else "photo_camera", filled = true)
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Text(stringResource(if (loc) R.string.perm_loc_title else R.string.perm_cam_title), Modifier.semantics { heading() }, style = SigapTheme.typography.headlineL, color = c.ink1)
                Text(stringResource(if (loc) R.string.perm_loc_body else R.string.perm_cam_body), style = SigapTheme.typography.bodyL, color = c.ink2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space4)) {
                points.forEach { (icon, title, body) -> DocPoint(icon, stringResource(title), body = stringResource(body), gap = SigapLayout.gap14) }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapDimens.space3, bottom = SigapDimens.space5),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space1),
        ) {
            Button(stringResource(R.string.perm_continue), onClick = onContinue, size = ButtonSize.Lg, fullWidth = true)
            Button(stringResource(R.string.perm_later), onClick = onLater, variant = ButtonVariant.Text, fullWidth = true)
            Text(
                stringResource(if (loc) R.string.perm_loc_later else R.string.perm_cam_later),
                Modifier.fillMaxWidth(),
                style = SigapTheme.typography.bodyS,
                color = c.ink3,
                textAlign = TextAlign.Center,
            )
        }
    }
}

const val PERMISSION_STEPS = 2

/**
 * Izin ditolak — termasuk ditolak permanen (permissions.jsx `PermissionDeniedScreen`): apa yang tetap bisa dipakai,
 * yang tidak tersedia, dan cara menyalakan lagi. Copy kamera disesuaikan ke foto saja (Keputusan tambahan #2).
 */
@Composable
fun PermissionDeniedScreen(kind: PermissionKind, onOpenSettings: () -> Unit, onContinue: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    val loc = kind == PermissionKind.Location
    val works = if (loc) {
        listOf(R.string.denied_loc_w1, R.string.denied_loc_w2, R.string.denied_loc_w3)
    } else {
        listOf(R.string.denied_cam_w1, R.string.denied_cam_w2, R.string.denied_cam_w3)
    }
    val blocked = if (loc) listOf(R.string.denied_loc_b1, R.string.denied_loc_b2, R.string.denied_loc_b3) else listOf(R.string.denied_cam_b1)
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding()) {
        TopAppBar("", onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = SigapDimens.space6, end = SigapDimens.space6, bottom = SigapDimens.space4),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
        ) {
            IconBadge(if (loc) "location_off" else "no_photography", size = SigapLayout.badge64, iconSize = SigapLayout.badgeIcon32, background = c.paper2, tint = c.ink2)
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Text(stringResource(if (loc) R.string.denied_loc_title else R.string.denied_cam_title), Modifier.semantics { heading() }, style = SigapTheme.typography.headlineL, color = c.ink1)
                Text(stringResource(if (loc) R.string.denied_loc_body else R.string.denied_cam_body), style = SigapTheme.typography.bodyM, color = c.ink2)
            }
            IconList(stringResource(R.string.denied_works), works.map { stringResource(it) }, "check_circle", c.success)
            IconList(stringResource(R.string.denied_blocked), blocked.map { stringResource(it) }, "remove_circle_outline", c.ink3)
            Row(
                Modifier.fillMaxWidth().background(c.paper2, SigapShapes.md).padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
                horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
            ) {
                Icon("settings", size = SigapLayout.icon18, tint = c.navy800)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2)) {
                    Text(stringResource(R.string.denied_how), style = SigapTheme.typography.titleS, color = c.ink1)
                    Text(stringResource(if (loc) R.string.denied_loc_steps else R.string.denied_cam_steps), style = SigapTheme.typography.bodyS, color = c.ink2)
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapDimens.space3, bottom = SigapDimens.space5),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space1),
        ) {
            Button(stringResource(R.string.denied_open_settings), onClick = onOpenSettings, size = ButtonSize.Lg, variant = ButtonVariant.Secondary, icon = "settings", fullWidth = true)
            Button(stringResource(R.string.denied_continue), onClick = onContinue, variant = ButtonVariant.Text, fullWidth = true)
        }
    }
}
