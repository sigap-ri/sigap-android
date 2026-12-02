package id.sigapri.platform

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** 112 lewat dialer (tanpa izin CALL_PHONE) — dipakai Beranda dan form laporan. */
fun dialEmergency(context: Context) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, "tel:112".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
