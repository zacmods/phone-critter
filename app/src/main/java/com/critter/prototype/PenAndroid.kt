package com.critter.prototype

import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

/**
 * The [Pen] on the phone: draws the forms (Forms*.kt) onto an Android canvas. Paths are rebuilt each
 * frame; the forms are small, so it's cheap. Glow is a shadow layer, which hardware drawing supports
 * from Android 9; the additive look (fire, fireflies) is BlendMode.PLUS, from Android 10 (our minimum).
 */
class AndroidPen(private val canvas: Canvas) : Pen {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val oval = Path()
    private val rect = RectF()
    private val matrix = Matrix()

    override fun save() { canvas.save() }
    override fun restore() { canvas.restore() }
    override fun translate(x: Float, y: Float) = canvas.translate(x, y)
    override fun rotate(radians: Float) = canvas.rotate(radians * 180f / PIF)
    override fun scale(sx: Float, sy: Float) = canvas.scale(sx, sy)

    private fun build(ops: List<PathOp>): Path {
        path.reset()
        for (op in ops) {
            when (op) {
                is PathOp.Move -> path.moveTo(op.x, op.y)
                is PathOp.Line -> path.lineTo(op.x, op.y)
                is PathOp.Quad -> path.quadTo(op.cx, op.cy, op.x, op.y)
                is PathOp.Cubic -> path.cubicTo(op.c1x, op.c1y, op.c2x, op.c2y, op.x, op.y)
                is PathOp.Close -> path.close()
                is PathOp.Oval -> {
                    rect.set(op.cx - op.rx, op.cy - op.ry, op.cx + op.rx, op.cy + op.ry)
                    if (op.rotation == 0f) {
                        path.addOval(rect, Path.Direction.CW)
                    } else {
                        oval.reset()
                        oval.addOval(rect, Path.Direction.CW)
                        matrix.setRotate(op.rotation * 180f / PIF, op.cx, op.cy)
                        oval.transform(matrix)
                        path.addPath(oval)
                    }
                }
            }
        }
        return path
    }

    override fun clip(path: List<PathOp>) {
        canvas.clipPath(build(path))
    }

    override fun draw(path: List<PathOp>, ink: PenInk, alpha: Float, stroke: Float, round: Boolean, glowColor: Int, glowBlur: Float, additive: Boolean) {
        paint.reset()
        paint.isAntiAlias = true
        paint.style = if (stroke > 0f) Paint.Style.STROKE else Paint.Style.FILL
        if (stroke > 0f) {
            paint.strokeWidth = stroke
            paint.strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
            paint.strokeJoin = Paint.Join.ROUND
        }
        when (ink) {
            is PenInk.Solid -> paint.color = fade(ink.argb, alpha)
            is PenInk.Linear -> {
                paint.shader = LinearGradient(ink.x0, ink.y0, ink.x1, ink.y1, ink.colors, ink.stops, Shader.TileMode.CLAMP)
                paint.alpha = (clampF(alpha, 0f, 1f) * 255f).toInt()
            }
            is PenInk.Radial -> {
                paint.shader = RadialGradient(ink.cx, ink.cy, ink.r, ink.colors, ink.stops, Shader.TileMode.CLAMP)
                paint.alpha = (clampF(alpha, 0f, 1f) * 255f).toInt()
            }
        }
        if (glowBlur > 0f) paint.setShadowLayer(glowBlur * 0.5f, 0f, 0f, fade(glowColor, alpha))
        if (additive) paint.blendMode = BlendMode.PLUS
        canvas.drawPath(build(path), paint)
    }
}
