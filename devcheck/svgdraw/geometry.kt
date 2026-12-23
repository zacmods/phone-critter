package androidx.compose.ui.geometry
// Real-behaving stand-ins for drawing pictures in devcheck/dogs.sh (not the compile stand-ins in stubs/).
data class Offset(val x: Float, val y: Float) {
    operator fun plus(o: Offset) = Offset(x + o.x, y + o.y)
    operator fun minus(o: Offset) = Offset(x - o.x, y - o.y)
    operator fun times(f: Float) = Offset(x * f, y * f)
    companion object { val Zero = Offset(0f, 0f) }
}
data class Size(val width: Float, val height: Float)
data class CornerRadius(val x: Float, val y: Float = x)
