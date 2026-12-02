package com.encamera.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

private fun circ(cx: Float, cy: Float, r: Float) =
    "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

object Ic {
    val settings = listOf("M4 7h10M18 7h2M4 17h2M10 17h10", circ(16f, 7f, 2f), circ(8f, 17f, 2f))
    val torch = listOf("M7 2h10v5l-2 3v12H9V10L7 7z", "M12 13v3")
    val fx = listOf(
        "M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z",
        "M19 16l.8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8z"
    )
    val af = listOf("M4 9V5h4M20 9V5h-4M4 15v4h4M20 15v4h-4", circ(12f, 12f, 2.5f))
    val flip = listOf(
        "M4 8h3l2-2.5h6L17 8h3v11H4z",
        "M9 13a3 3 0 0 1 5.2-2M14.5 9v2h-2M15 13a3 3 0 0 1-5.2 2M9.5 17v-2h2"
    )
    val wb = listOf(
        listOf(circ(12f, 12f, 8f), "M8.5 16l3.5-8 3.5 8M9.8 13.5h4.4"),
        listOf(
            circ(12f, 12f, 3.5f),
            "M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6L7 7M17 17l1.4 1.4M18.4 5.6L17 7M7 17l-1.4 1.4"
        ),
        listOf("M7 18h10a4 4 0 0 0 .5-8A5.5 5.5 0 0 0 7 9.5 4.3 4.3 0 0 0 7 18z"),
        listOf("M9 18h6M10 21h4M8.5 14.5a6 6 0 1 1 7 0c-.9.8-1.5 1.6-1.5 2.5h-4c0-.9-.6-1.7-1.5-2.5z")
    )
}

@Composable
fun SvgIcon(paths: List<String>, iconSize: Dp, color: Color, modifier: Modifier = Modifier) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(iconSize)) {
        scale(this.size.minDimension / 24f, Offset.Zero) {
            val stroke = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            parsed.forEach { drawPath(it, color, style = stroke) }
        }
    }
}

@Composable
fun LiveIcon(iconSize: Dp, color: Color) {
    Canvas(Modifier.size(iconSize)) {
        scale(this.size.minDimension / 24f, Offset.Zero) {
            val c = Offset(12f, 12f)
            drawCircle(color, 2.4f, c)
            drawCircle(
                color, 5.5f, c,
                style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(
                color, 9f, c,
                style = Stroke(
                    width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5f, 3f))
                )
            )
        }
    }
}
