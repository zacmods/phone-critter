package androidx.compose.ui.input.pointer
import androidx.compose.ui.Modifier
interface PointerInputScope : androidx.compose.ui.unit.Density
interface AwaitPointerEventScope
class PointerInputChange(val position: androidx.compose.ui.geometry.Offset) { fun consume() {} }
fun Modifier.pointerInput(key1: Any?, block: suspend PointerInputScope.() -> Unit): Modifier = this
