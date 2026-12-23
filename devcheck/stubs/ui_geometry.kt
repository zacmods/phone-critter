package androidx.compose.ui.geometry
class Offset(val x: Float, val y: Float) { operator fun plus(other: Offset): Offset = this; companion object { val Zero = Offset(0f, 0f) } }
class Size(val width: Float, val height: Float)
class CornerRadius(val x: Float, val y: Float = x)
class Rect(val left: Float, val top: Float, val right: Float, val bottom: Float) { val width: Float get() = right - left; val height: Float get() = bottom - top }
