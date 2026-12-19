package com.styleconnect.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

private val Words = listOf("StyleConnect", "привет", "SC", "друзья", "чат")

/** Фон чата: узор из сердечек, звёздочек, фигур и надписей. */
fun DrawScope.drawChatPattern(dark: Boolean) {
    val base = if (dark) Color.White else Color(0xFF1B3A5C)
    val col = base.copy(alpha = if (dark) 0.06f else 0.08f)
    val cell = 92.dp.toPx()
    val r = 10.dp.toPx()
    val st = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true; color = col.toArgb(); textSize = 13.sp.toPx()
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    var row = 0
    var y = cell / 2
    while (y < size.height + cell) {
        var x = if (row % 2 == 0) cell / 2 else cell
        var c = 0
        while (x < size.width + cell) {
            val k = (row * 3 + c * 5 + row * c) % 8
            val ang = ((row * 37 + c * 53) % 50 - 25).toFloat()
            rotate(ang, Offset(x, y)) {
                when (k) {
                    0 -> {
                        val p = Path()
                        p.moveTo(x, y + r)
                        p.cubicTo(x - 2 * r, y - r * 0.2f, x - r, y - r * 1.4f, x, y - r * 0.4f)
                        p.cubicTo(x + r, y - r * 1.4f, x + 2 * r, y - r * 0.2f, x, y + r)
                        drawPath(p, col, style = st)
                    }
                    1 -> {
                        val p = Path()
                        for (i in 0 until 10) {
                            val rad = if (i % 2 == 0) r * 1.1f else r * 0.45f
                            val a = Math.PI * i / 5 - Math.PI / 2
                            val px = x + (rad * Math.cos(a)).toFloat(); val py = y + (rad * Math.sin(a)).toFloat()
                            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                        }
                        p.close(); drawPath(p, col, style = st)
                    }
                    2 -> drawCircle(col, r * 0.8f, Offset(x, y), style = st)
                    3 -> { drawLine(col, Offset(x - r, y), Offset(x + r, y), st.width, StrokeCap.Round); drawLine(col, Offset(x, y - r), Offset(x, y + r), st.width, StrokeCap.Round) }
                    4 -> {
                        val p = Path()
                        p.moveTo(x - r * 1.6f, y)
                        p.quadraticBezierTo(x - r * 0.8f, y - r, x, y)
                        p.quadraticBezierTo(x + r * 0.8f, y + r, x + r * 1.6f, y)
                        drawPath(p, col, style = st)
                    }
                    5, 6 -> drawIntoCanvas { cv -> cv.nativeCanvas.drawText(Words[(row + c) % Words.size], x - r * 2f, y + r * 0.4f, paint) }
                    else -> {
                        val p = Path()
                        p.moveTo(x, y - r); p.lineTo(x + r, y + r * 0.8f); p.lineTo(x - r, y + r * 0.8f); p.close()
                        drawPath(p, col, style = st)
                    }
                }
            }
            x += cell; c++
        }
        y += cell * 0.8f; row++
    }
}
