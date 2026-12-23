package androidx.compose.foundation.gestures
import androidx.compose.ui.input.pointer.*
suspend fun PointerInputScope.awaitEachGesture(block: suspend AwaitPointerEventScope.() -> Unit) {}
suspend fun AwaitPointerEventScope.awaitFirstDown(requireUnconsumed: Boolean = true): PointerInputChange = TODO()
suspend fun PointerInputScope.detectVerticalDragGestures(onDragStart: (androidx.compose.ui.geometry.Offset) -> Unit = {}, onDragEnd: () -> Unit = {}, onDragCancel: () -> Unit = {}, onVerticalDrag: (change: PointerInputChange, dragAmount: Float) -> Unit) {}
suspend fun PointerInputScope.detectTapGestures(onDoubleTap: ((Any) -> Unit)? = null, onLongPress: ((Any) -> Unit)? = null, onPress: suspend (Any) -> Unit = {}, onTap: ((Any) -> Unit)? = null) {}
