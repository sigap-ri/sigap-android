package id.sigapri.designsystem.map

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ujung pin di dalam kotak MapPin 48×52 dp (MapPin.jsx: `translate(-50%,-100%)`). */
val PinTipX: Dp = 24.dp
val PinTipY: Dp = 52.dp

/** Menaruh [id.sigapri.designsystem.component.incident.MapPin] sehingga ujungnya tepat di ([x], [y]) parent. */
fun Modifier.pinTipAt(x: Dp, y: Dp): Modifier = offset(x - PinTipX, y - PinTipY)

/** Menaruh elemen berukuran [size] dengan pusatnya di ([x], [y]) parent (ClusterPin: `translate(-50%,-50%)`). */
fun Modifier.centerAt(x: Dp, y: Dp, size: Dp): Modifier = offset(x - size / 2, y - size / 2)

/** Kotak ClusterPin 56×56 dp (ClusterPin.jsx). */
val ClusterPinSize: Dp = 56.dp

/** Pusat kepala pin 28 dp di atas ujungnya — cluster menggantikan pin di posisi kepala, bukan di ujung. */
val PinHeadOffsetY: Dp = 28.dp

/** Menaruh [id.sigapri.designsystem.component.screen.UserDot] (44 dp) dengan pusat di ([x], [y]). */
fun Modifier.userDotAt(x: Dp, y: Dp): Modifier = centerAt(x, y, 44.dp)
