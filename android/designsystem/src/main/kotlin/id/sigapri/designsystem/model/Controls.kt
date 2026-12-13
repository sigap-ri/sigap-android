package id.sigapri.designsystem.model

/** Jenis Area Pantau (WatchAreaItem.jsx) dengan ikon Material Symbols. */
enum class WatchAreaKind(val icon: String) { Current("my_location"), Home("home"), Work("work"), Other("location_on") }

/** Tanda pada slider (nilai + label). */
data class SliderMark(val value: Float, val label: String)
