package com.styleconnect.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** StyleConnect's own icon set, drawn on a 24x24 grid. "F:" marks a filled shape. */
private val IconData: Map<String, List<String>> = mapOf(
    "send" to listOf("M21 3L10 14", "M21 3l-7 18-4-7-7-4z"),
    "mic" to listOf("M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3z", "M5 11a7 7 0 0 0 14 0", "M12 18v3"),
    "attach" to listOf("M20 11l-8 8a5 5 0 0 1-7-7l8-8a3.5 3.5 0 0 1 5 5l-8 8a2 2 0 0 1-3-3l7-7"),
    "smile" to listOf("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M8 14s1.5 2.5 4 2.5S16 14 16 14", "F:M7.9 9.5a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z", "F:M13.9 9.5a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
    "sticker" to listOf("M5 3h14a2 2 0 0 1 2 2v9l-7 7H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M14 21v-5a2 2 0 0 1 2-2h5", "F:M7.4 9a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z", "F:M12.9 9a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
    "back" to listOf("M15 5l-7 7 7 7"),
    "more" to listOf("F:M10.2 5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0z", "F:M10.2 12a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0z", "F:M10.2 19a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0z"),
    "menu" to listOf("M4 6h16", "M4 12h16", "M4 18h16"),
    "search" to listOf("M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0z", "M20 20l-4-4"),
    "pin" to listOf("M9 3h6l-1 6 3 3H7l3-3z", "M12 12v9"),
    "bell" to listOf("M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z", "M10 21a2 2 0 0 0 4 0"),
    "bellOff" to listOf("M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z", "M10 21a2 2 0 0 0 4 0", "M3 3l18 18"),
    "trash" to listOf("M4 7h16", "M9 7V4h6v3", "M6 7l1 13h10l1-13", "M10 11v6", "M14 11v6"),
    "clear" to listOf("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M9 9l6 6", "M15 9l-6 6"),
    "reply" to listOf("M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 6 6v3"),
    "forward" to listOf("M15 14l5-5-5-5", "M20 9H10a6 6 0 0 0-6 6v3"),
    "copy" to listOf("M8 8h12v12H8z", "M16 8V4H4v12h4"),
    "edit" to listOf("M4 20l1-4L16 5l3 3L8 19z", "M14 7l3 3"),
    "block" to listOf("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M5.6 5.6l12.8 12.8"),
    "users" to listOf("M5.5 8a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0z", "M2 20a7 7 0 0 1 14 0", "M16 4.5a3.5 3.5 0 0 1 0 7", "M18 14a6 6 0 0 1 4 6"),
    "user" to listOf("M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z", "M4 21a8 8 0 0 1 16 0"),
    "chat" to listOf("M5 4h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-9l-5 4v-4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z"),
    "contacts" to listOf("M6 3h12a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H6z", "M3 8h3", "M3 12h3", "M3 16h3", "M10.5 10a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M9 17a3.5 3.5 0 0 1 7 0"),
    "settings" to listOf("M4 6h9", "M17 6h3", "M4 12h3", "M11 12h9", "M4 18h11", "M19 18h1", "M13 6a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M7 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z", "M15 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"),
    "link" to listOf("M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1", "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"),
    "check" to listOf("M5 12l5 5 9-10"),
    "check2" to listOf("M1.5 12.5l4.5 4.5 9-10", "M11 16l1.5 1.5 9-10.5"),
    "clock" to listOf("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M12 7v5l3 2"),
    "eyeOff" to listOf("M3 3l18 18", "M10.6 6.1A9.8 9.8 0 0 1 12 6c5 0 8.5 4 9.5 6a14 14 0 0 1-2.6 3.3", "M6.5 7.5A14 14 0 0 0 2.5 12c1 2 4.5 6 9.5 6 1.4 0 2.6-.3 3.7-.8", "M9.9 10a3 3 0 0 0 4.1 4.1"),
    "eye" to listOf("M2.5 12c1-2 4.5-6 9.5-6s8.5 4 9.5 6c-1 2-4.5 6-9.5 6S3.5 14 2.5 12z", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"),
    "download" to listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"),
    "close" to listOf("M6 6l12 12", "M18 6L6 18"),
    "speaker" to listOf("M4 9v6h4l5 4V5L8 9z", "M16 9a4 4 0 0 1 0 6", "M18.5 6.5a8 8 0 0 1 0 11"),
    "phone" to listOf("M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z"),
    "video" to listOf("M3 7h12v10H3z", "M15 11l6-4v10l-6-4"),
    "camera" to listOf("M4 7h3l2-3h6l2 3h3v13H4z", "M8.5 13.5a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0z"),
    "play" to listOf("F:M8 5v14l11-7z"),
    "pause" to listOf("F:M7 5h4v14H7zM13 5h4v14h-4z"),
    "stop" to listOf("F:M6 6h12v12H6z"),
    "image" to listOf("M4 5h16v14H4z", "M4 16l5-5 4 4 3-3 4 4", "F:M14.2 9.5a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0z"),
    "file" to listOf("M6 3h8l5 5v13H6z", "M14 3v5h5"),
    "star" to listOf("M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z"),
    "logout" to listOf("M10 4H5v16h5", "M15 8l4 4-4 4", "M19 12H9"),
    "info" to listOf("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M12 11v6", "F:M10.9 7.5a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
    "at" to listOf("M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z", "M16 8v5a2.5 2.5 0 0 0 5 0v-1a9 9 0 1 0-3.5 7.1"),
    "refresh" to listOf("M20 5v5h-5", "M4 19v-5h5", "M5.5 9A8 8 0 0 1 19 10", "M18.5 15A8 8 0 0 1 5 14"),
    "plus" to listOf("M12 5v14", "M5 12h14"),
    "lock" to listOf("M6 11h12v9H6z", "M8 11V8a4 4 0 0 1 8 0v3"),
)

@Composable
fun Ico(name: String, size: Dp = 24.dp, tint: Color = Color.Unspecified, stroke: Float = 1.8f) {
    val color = if (tint == Color.Unspecified) LocalContentColor.current else tint
    val shapes = remember(name) {
        IconData[name].orEmpty().map { d ->
            val filled = d.startsWith("F:")
            val path = PathParser().parsePathString(if (filled) d.substring(2) else d).toPath()
            Pair(filled, path)
        }
    }
    Canvas(Modifier.size(size)) {
        scale(this.size.minDimension / 24f, Offset.Zero) {
            shapes.forEach { (filled, path) ->
                if (filled) drawPath(path, color, style = Fill)
                else drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
