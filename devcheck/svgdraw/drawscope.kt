package androidx.compose.ui.graphics.drawscope
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
sealed class DrawStyle
object Fill : DrawStyle()
class Stroke(val width: Float = 0f, val miter: Float = 4f, val cap: StrokeCap = StrokeCap.Butt) : DrawStyle()

/** Records drawing as SVG, with real rotate, scale, translate and clipRect. */
class DrawScope(val size: Size) {
    val center: Offset get() = Offset(size.width / 2f, size.height / 2f)
    val out = StringBuilder()
    private var clips = 0
    private fun paint(color: Color, alpha: Float, style: DrawStyle): String = when (style) {
        is Stroke -> "fill=\"none\" stroke=\"${color.hex}\" stroke-width=\"${style.width}\" stroke-linecap=\"${style.cap.svg}\" opacity=\"${alpha * color.alpha}\""
        else -> "fill=\"${color.hex}\" opacity=\"${alpha * color.alpha}\""
    }
    fun drawOval(color: Color, topLeft: Offset = Offset.Zero, size: Size = this.size, alpha: Float = 1f, style: DrawStyle = Fill) {
        out.append("<ellipse cx=\"${topLeft.x + size.width / 2}\" cy=\"${topLeft.y + size.height / 2}\" rx=\"${size.width / 2}\" ry=\"${size.height / 2}\" ${paint(color, alpha, style)}/>")
    }
    fun drawCircle(color: Color, radius: Float = 0f, center: Offset = this.center, alpha: Float = 1f, style: DrawStyle = Fill) {
        out.append("<circle cx=\"${center.x}\" cy=\"${center.y}\" r=\"$radius\" ${paint(color, alpha, style)}/>")
    }
    fun drawLine(color: Color, start: Offset, end: Offset, strokeWidth: Float = 0f, cap: StrokeCap = StrokeCap.Butt, alpha: Float = 1f) {
        out.append("<line x1=\"${start.x}\" y1=\"${start.y}\" x2=\"${end.x}\" y2=\"${end.y}\" ${paint(color, alpha, Stroke(strokeWidth, cap = cap))}/>")
    }
    fun drawRoundRect(color: Color, topLeft: Offset = Offset.Zero, size: Size = this.size, cornerRadius: CornerRadius = CornerRadius(0f), style: DrawStyle = Fill, alpha: Float = 1f) {
        out.append("<rect x=\"${topLeft.x}\" y=\"${topLeft.y}\" width=\"${size.width}\" height=\"${size.height}\" rx=\"${cornerRadius.x}\" ${paint(color, alpha, style)}/>")
    }
    fun drawPath(path: Path, color: Color, alpha: Float = 1f, style: DrawStyle = Fill) {
        out.append("<path d=\"${(path as SvgPath).d}\" ${paint(color, alpha, style)}/>")
    }
    fun open(transform: String) { out.append("<g transform=\"$transform\">") }
    fun openClip(l: Float, t: Float, r: Float, b: Float) {
        clips++
        out.append("<clipPath id=\"k${System.identityHashCode(this)}_$clips\"><rect x=\"$l\" y=\"$t\" width=\"${r - l}\" height=\"${b - t}\"/></clipPath><g clip-path=\"url(#k${System.identityHashCode(this)}_$clips)\">")
    }
    fun end() { out.append("</g>") }
}
inline fun DrawScope.rotate(degrees: Float, pivot: Offset = center, block: DrawScope.() -> Unit) { open("rotate($degrees ${pivot.x} ${pivot.y})"); block(); end() }
inline fun DrawScope.scale(scaleX: Float, scaleY: Float, pivot: Offset = center, block: DrawScope.() -> Unit) {
    open("translate(${pivot.x} ${pivot.y}) scale($scaleX $scaleY) translate(${-pivot.x} ${-pivot.y})"); block(); end()
}
inline fun DrawScope.translate(left: Float = 0.0f, top: Float = 0.0f, block: DrawScope.() -> Unit) { open("translate($left $top)"); block(); end() }
inline fun DrawScope.clipRect(left: Float = 0.0f, top: Float = 0.0f, right: Float = size.width, bottom: Float = size.height, block: DrawScope.() -> Unit) {
    openClip(left, top, right, bottom); block(); end()
}
