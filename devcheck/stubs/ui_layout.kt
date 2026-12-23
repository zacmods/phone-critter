package androidx.compose.ui.layout
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
fun Modifier.onSizeChanged(onSizeChanged: (IntSize) -> Unit): Modifier = this
interface LayoutCoordinates
fun Modifier.onGloballyPositioned(onGloballyPositioned: (LayoutCoordinates) -> Unit): Modifier = this
fun LayoutCoordinates.positionInRoot(): androidx.compose.ui.geometry.Offset = TODO()
interface ContentScale { companion object { val Crop: ContentScale = TODO(); val Fit: ContentScale = TODO() } }
fun LayoutCoordinates.boundsInRoot(): androidx.compose.ui.geometry.Rect = TODO()
