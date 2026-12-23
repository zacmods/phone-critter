package androidx.compose.ui.input.nestedscroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
class NestedScrollSource private constructor(val v: Int) { companion object { val Drag = NestedScrollSource(1); val Fling = NestedScrollSource(2) } }
interface NestedScrollConnection {
    fun onPreScroll(available: Offset, source: NestedScrollSource): Offset = Offset.Zero
    fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = Offset.Zero
    suspend fun onPreFling(available: Velocity): Velocity = Velocity.Zero
    suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = Velocity.Zero
}
class NestedScrollDispatcher
fun Modifier.nestedScroll(connection: NestedScrollConnection, dispatcher: NestedScrollDispatcher? = null): Modifier = this
