package androidx.compose.ui.graphics
interface Shape
val RectangleShape: Shape = TODO()
class Color(val v: Long) {
    constructor(v: Int) : this(v.toLong())
    fun copy(alpha: Float = 1f, red: Float = 0f, green: Float = 0f, blue: Float = 0f): Color = this
    companion object { val White = Color(0); val Black = Color(0); val Unspecified = Color(0); val Transparent = Color(0) }
}
abstract class Brush { companion object {
    fun verticalGradient(colors: List<Color>, startY: Float = 0f, endY: Float = Float.POSITIVE_INFINITY): Brush = TODO()
    fun radialGradient(colors: List<Color>, center: androidx.compose.ui.geometry.Offset = androidx.compose.ui.geometry.Offset.Zero, radius: Float = Float.POSITIVE_INFINITY): Brush = TODO()
} }
interface ImageBitmap
fun android.graphics.Bitmap.asImageBitmap(): ImageBitmap = TODO()

interface Path { fun moveTo(x: Float, y: Float); fun lineTo(x: Float, y: Float); fun quadraticBezierTo(x1: Float, y1: Float, x2: Float, y2: Float); fun close() }
fun Path(): Path = TODO()
class StrokeCap { companion object { val Butt = StrokeCap(); val Round = StrokeCap() } }
class StrokeJoin { companion object { val Miter = StrokeJoin(); val Round = StrokeJoin(); val Bevel = StrokeJoin() } }
class TransformOrigin(val pivotFractionX: Float, val pivotFractionY: Float)
interface GraphicsLayerScope : androidx.compose.ui.unit.Density {
    var scaleX: Float; var scaleY: Float; var rotationZ: Float; var alpha: Float; var translationX: Float; var translationY: Float; var transformOrigin: TransformOrigin
}
fun androidx.compose.ui.Modifier.graphicsLayer(block: GraphicsLayerScope.() -> Unit): androidx.compose.ui.Modifier = this

enum class ClipOp { Difference, Intersect }
interface Canvas
val Canvas.nativeCanvas: android.graphics.Canvas get() = TODO()
