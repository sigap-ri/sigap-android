package id.sigapri.ui

import android.content.res.Resources
import androidx.annotation.StringRes

/** Pesan singkat (toast/Snackbar) dari ViewModel; teksnya dirangkai di layar dari resource string. */
data class UiMessage(@StringRes val res: Int, val arg: Any? = null, val arg2: Any? = null) {
    fun format(resources: Resources): String {
        val args = listOfNotNull(arg, arg2).toTypedArray()
        return if (args.isEmpty()) resources.getString(res) else resources.getString(res, *args)
    }
}
