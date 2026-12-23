package com.jeiel85.silmungchi.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import com.jeiel85.silmungchi.core.Pattern
import kotlin.math.cos
import kotlin.math.sin

val YARN = listOf(Color(0xFFF0E3C8), Color(0xFFDD6A54), Color(0xFF35506F), Color(0xFFE5A83B), Color(0xFF4F8C68), Color(0xFFA98AC4), Color(0xFF7DBAD3), Color(0xFFEE9FB2))
val WALL = Color(0xFFD5DFD2)
val INK = Color(0xFF2B3A36)
private val WOOD = Color(0xFFB98A5E)
private val FUR = Color(0xFFF4E8D6)
private fun Color.dark(f: Float) = lerp(this, Color(0xFF1E1420), f)
private fun Color.light(f: Float) = lerp(this, Color.White, f)

fun DrawScope.ball(at: Offset, r: Float, colour: Color?, turn: Float, mark: Int? = null) {
    if (r < 1f) return
    val c = colour ?: Color(0xFFA9ADA6)
    drawCircle(Color.Black.copy(alpha = .14f), r, at + Offset(0f, r * .16f))
    drawCircle(Brush.radialGradient(listOf(c.light(.22f), c, c.dark(.28f)), at + Offset(-r * .35f, -r * .4f), r * 1.7f), r, at)
    if (colour == null) { // not seen yet: wrapped in paper
        drawArc(c.dark(.25f), 200f, 140f, false, at - Offset(r * .5f, r * .45f), Size(r, r * .8f), style = Stroke(r * .14f, cap = StrokeCap.Round))
        drawCircle(c.dark(.25f), r * .09f, at + Offset(0f, r * .5f)); return
    }
    clipPath(Path().apply { addOval(Rect(at, r)) }) {
        for (band in 0..1) for (k in -3..3) {
            val a = turn + band * 1.25f; val d = Offset(cos(a), sin(a)); val n = Offset(-d.y, d.x)
            val mid = at + n * (k * r * .3f)
            val p = Path().apply { (mid - d * r * 1.1f).let { moveTo(it.x, it.y) }; val q = mid + n * (r * .28f); val e = mid + d * r * 1.1f; quadraticTo(q.x, q.y, e.x, e.y) }
            if (band == 1 || k < 1) drawPath(p, if (band == 0) c.dark(.2f).copy(alpha = .7f) else c.light(.3f).copy(alpha = .55f), style = Stroke(r * .085f, cap = StrokeCap.Round))
        }
    }
    if (mark != null) sign(at, r * .42f, mark, if (mark == 0 || mark == 3 || mark == 6 || mark == 7) INK else Color.White)
}

/** A different sign per colour, for those who cannot rely on the colours alone. */
private fun DrawScope.sign(at: Offset, r: Float, i: Int, c: Color) {
    val s = Stroke(r * .32f, cap = StrokeCap.Round)
    fun line(ax: Float, ay: Float, bx: Float, by: Float) = drawLine(c, at + Offset(ax * r, ay * r), at + Offset(bx * r, by * r), s.width, StrokeCap.Round)
    when (i) {
        0 -> drawCircle(c, r * .8f, at, style = s); 1 -> { line(-.8f, 0f, .8f, 0f); line(0f, -.8f, 0f, .8f) }; 2 -> line(-.8f, 0f, .8f, 0f)
        3 -> { line(-.8f, .6f, 0f, -.7f); line(0f, -.7f, .8f, .6f); line(-.8f, .6f, .8f, .6f) }; 4 -> { line(-.7f, -.7f, .7f, .7f); line(-.7f, .7f, .7f, -.7f) }
        5 -> drawCircle(c, r * .45f, at); 6 -> { line(-.7f, -.5f, .7f, -.5f); line(-.7f, .5f, .7f, .5f) }; else -> { line(-.7f, -.4f, 0f, .5f); line(0f, .5f, .7f, -.4f) }
    }
}

/** Stitches [x, y] as knitted Vs; [shown] tells how far each is done (0–1). */
fun DrawScope.knit(p: Pattern, at: Offset, side: Float, colours: List<Color>, shown: (Int) -> Float) {
    val c = side / Pattern.W
    for (i in p.cells.indices) {
        val o = at + Offset((i % Pattern.W + .5f) * c, (i / Pattern.W + .5f) * c)
        val f = shown(i)
        if (f <= 0f) { drawCircle(INK.copy(alpha = .13f), c * .09f, o); continue }
        val y = colours[p.cells[i]]; val w = c * .5f * f
        val foot = o + Offset(0f, c * .52f)
        drawLine(y.dark(.16f), o + Offset(c * .27f, -c * .3f), foot + Offset(c * .06f, 0f), w, StrokeCap.Round)
        drawLine(y.light(.07f), o + Offset(-c * .27f, -c * .3f), foot - Offset(c * .06f, 0f), w, StrokeCap.Round)
    }
}

fun DrawScope.basket(r: Rect, lift: Float, glow: Boolean) {
    val round = CornerRadius(r.width * .26f)
    drawRoundRect(Color.Black.copy(alpha = .10f), r.topLeft + Offset(0f, r.width * .07f), r.size, round)
    drawRoundRect(WOOD.dark(.35f), r.topLeft, r.size, round)
    drawRoundRect(if (glow) Color(0xFFF7DFA8) else WOOD.light(.18f + lift * .3f), r.topLeft, r.size, round, style = Stroke(r.width * .075f))
}

fun DrawScope.weave(r: Rect) {
    val h = r.width * .36f; val top = r.bottom - h
    drawRoundRect(WOOD, Offset(r.left, top), Size(r.width, h), CornerRadius(r.width * .2f))
    val n = 5; val w = r.width / n
    for (row in 0..1) for (k in 0 until n) if ((k + row) % 2 == 0)
        drawRoundRect(WOOD.light(.22f), Offset(r.left + k * w + w * .1f, top + h * (.12f + row * .42f)), Size(w * .8f, h * .32f), CornerRadius(w * .2f))
}

/** Sleeps until something is being knitted, then watches. */
fun DrawScope.cat(at: Offset, s: Float, time: Float, awake: Float, look: Offset) {
    val breath = 1f + .025f * sin(time * 1.6f)
    val shade = FUR.dark(.12f); val patch = Color(0xFFDFA367)
    val tail = Path().apply { moveTo(at.x + s * .8f, at.y - s * .12f); cubicTo(at.x + s * 1.35f, at.y - s * .05f, at.x + s * 1.3f, at.y + s * .5f, at.x + s * (1.0f + .12f * sin(time * (1.2f + awake * 2))), at.y + s * .62f) }
    drawPath(tail, patch, style = Stroke(s * .17f, cap = StrokeCap.Round))
    drawOval(shade, at + Offset(-s * .55f, -s * .72f * breath), Size(s * 1.5f, s * .74f * breath))
    drawOval(FUR, at + Offset(-s * .55f, -s * .74f * breath), Size(s * 1.44f, s * .7f * breath))
    drawOval(patch, at + Offset(s * .3f, -s * .74f * breath), Size(s * .5f, s * .3f))
    val head = at + Offset(-s * .5f, -s * (.42f + .22f * awake)); val r = s * .4f
    for (d in listOf(-1f, 1f)) drawPath(Path().apply { moveTo(head.x + d * r * .9f, head.y - r * .25f); lineTo(head.x + d * r * .82f, head.y - r * 1.25f); lineTo(head.x + d * r * .15f, head.y - r * .85f); close() }, if (d > 0) patch else FUR)
    drawOval(FUR, head - Offset(r * 1.08f, r * .92f), Size(r * 2.16f, r * 1.84f))
    for (d in listOf(-1f, 1f)) {
        val e = head + Offset(d * r * .45f, r * .02f)
        drawCircle(Color(0xFFF2B5A8).copy(alpha = .6f), r * .16f, e + Offset(d * r * .22f, r * .3f))
        if (awake > .5f) { val l = look - e; val len = l.getDistance().coerceAtLeast(1f); drawCircle(INK, r * .15f, e + l / len * (r * .05f)); drawCircle(Color.White, r * .05f, e + Offset(-r * .04f, -r * .06f)) }
        else drawArc(INK, 20f, 140f, false, e - Offset(r * .17f, r * .15f), Size(r * .34f, r * .24f), style = Stroke(r * .07f, cap = StrokeCap.Round))
    }
    drawCircle(Color(0xFFD98778), r * .08f, head + Offset(0f, r * .24f))
}
