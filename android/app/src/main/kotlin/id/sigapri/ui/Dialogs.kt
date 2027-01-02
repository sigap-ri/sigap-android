package id.sigapri.ui

import android.content.Context
import android.content.DialogInterface
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import id.sigapri.R
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.view.sigapColor

/** Konfirmasi hapus foto yang sudah terkirim: tidak bisa dibatalkan. */
fun Context.confirmDeletePhoto(onConfirm: () -> Unit) {
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.photo_delete_title)
        .setMessage(R.string.photo_delete_body)
        .setNegativeButton(DsR.string.sigap_cancel, null)
        .setPositiveButton(R.string.photo_delete) { _, _ -> onConfirm() }
        .show()
        .getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(sigapColor(DsR.color.sigap_error))
}
