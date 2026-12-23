package androidx.compose.ui
interface Modifier { infix fun then(other: Modifier): Modifier = other; companion object : Modifier }
interface Alignment {
    interface Horizontal
    interface Vertical
    companion object {
        val TopStart: Alignment = TODO(); val Center: Alignment = TODO(); val BottomCenter: Alignment = TODO(); val TopCenter: Alignment = TODO()
        val CenterVertically: Vertical = TODO(); val Top: Vertical = TODO()
        val CenterHorizontally: Horizontal = TODO(); val End: Horizontal = TODO(); val Start: Horizontal = TODO()
    }
}
