package androidx.compose.ui.unit
class Dp { companion object { val Unspecified = Dp() } }
class TextUnit { companion object { val Unspecified = TextUnit() } }
val Int.dp: Dp get() = Dp()
val Float.dp: Dp get() = Dp()
val Int.sp: TextUnit get() = TextUnit()

class IntSize(val width: Int, val height: Int) { companion object { val Zero = IntSize(0, 0) } }
interface Density { fun Dp.toPx(): Float; fun Float.toDp(): Dp }

class Velocity(val x: Float, val y: Float) { companion object { val Zero = Velocity(0f, 0f) } }
