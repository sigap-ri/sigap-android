package id.sigapri.designsystem.map

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import id.sigapri.designsystem.theme.SigapLayout
import kotlin.math.hypot

/** Satu pin atau cluster hasil [clusterPins]. [x]/[y] = titik jangkar di layar (ujung pin / pusat cluster). */
@Immutable
data class PinGroup<T>(val items: List<T>, val x: Dp, val y: Dp) {
    val isCluster: Boolean get() = items.size > 1
}

/**
 * Menggabungkan pin yang jaraknya kurang dari [minDistance] (default 48 dp, prompt Tahap 4) menjadi cluster.
 * Urutan [points] menentukan prioritas: titik pertama menjadi jangkar awal. Posisi cluster = rata-rata anggotanya;
 * penggabungan diulang sampai tidak ada dua grup yang berjarak < [minDistance]. Fungsi murni (diuji unit).
 */
fun <T> clusterPins(points: List<Pair<T, DpPoint>>, minDistance: Dp = SigapLayout.clusterDistance): List<PinGroup<T>> {
    class Group(val items: MutableList<T>, var sx: Float, var sy: Float) {
        val x get() = sx / items.size
        val y get() = sy / items.size
    }
    val limit = minDistance.value
    val groups = mutableListOf<Group>()
    for ((item, p) in points) {
        val near = groups.firstOrNull { hypot(it.x - p.x.value, it.y - p.y.value) < limit }
        if (near != null) {
            near.items += item; near.sx += p.x.value; near.sy += p.y.value
        } else {
            groups += Group(mutableListOf(item), p.x.value, p.y.value)
        }
    }
    var merged = true
    while (merged) {
        merged = false
        loop@ for (i in groups.indices) for (j in i + 1 until groups.size) {
            val a = groups[i]
            val b = groups[j]
            if (hypot(a.x - b.x, a.y - b.y) < limit) {
                a.items += b.items; a.sx += b.sx; a.sy += b.sy
                groups.removeAt(j)
                merged = true
                break@loop
            }
        }
    }
    return groups.map { PinGroup(it.items.toList(), Dp(it.x), Dp(it.y)) }
}
