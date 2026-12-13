package id.sigapri.designsystem.model

import androidx.annotation.StringRes
import id.sigapri.designsystem.R

/** Jenis entri riwayat perubahan (AuditItem.jsx `AUDIT_ICONS`). */
enum class AuditKind(val icon: String) {
    Status("swap_vert"), Update("campaign"), Merge("call_merge"), Split("call_split"), Create("add_location"),
}

/** Jenis catatan sistem (components/feedback/SystemNote.jsx `SYSTEM_NOTE_KINDS`). */
enum class SystemNoteKind(val icon: String, @StringRes val labelRes: Int) {
    Adjustment("published_with_changes", R.string.sigap_system_adjustment),
    Inconsistency("help", R.string.sigap_system_inconsistency),
    Merge("call_merge", R.string.sigap_system_merge),
    Moderation("visibility_off", R.string.sigap_system_moderation),
}
