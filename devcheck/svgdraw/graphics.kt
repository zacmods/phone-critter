package androidx.compose.ui.graphics
class Color(val value: Long) {
    constructor(v: Int) : this(v.toLong() and 0xFFFFFFFFL)
    val hex: String get() = "#%06X".format(value and 0xFFFFFF)
    val alpha: Float get() = ((value shr 24) and 0xFF) / 255f
    fun copy(alpha: Float): Color = Color(((alpha * 255).toLong() shl 24) or (value and 0xFFFFFF))
    companion object { val White = Color(0xFFFFFFFF); val Black = Color(0xFF000000) }
}
interface Path { fun moveTo(x: Float, y: Float); fun lineTo(x: Float, y: Float); fun quadraticBezierTo(x1: Float, y1: Float, x2: Float, y2: Float); fun close() }
class SvgPath : Path {
    val d = StringBuilder()
    override fun moveTo(x: Float, y: Float) { d.append("M$x $y ") }
    override fun lineTo(x: Float, y: Float) { d.append("L$x $y ") }
    override fun quadraticBezierTo(x1: Float, y1: Float, x2: Float, y2: Float) { d.append("Q$x1 $y1 $x2 $y2 ") }
    override fun close() { d.append("Z ") }
}
fun Path(): Path = SvgPath()
class StrokeCap private constructor(val svg: String) { companion object { val Butt = StrokeCap("butt"); val Round = StrokeCap("round") } }
