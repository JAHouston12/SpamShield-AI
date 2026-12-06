package com.spamshield.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ShieldMark { Check, Alert, None }

/** The SpamShield shield, drawn by hand so it needs no icon library and scales cleanly. */
@Composable
fun ShieldIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    mark: ShieldMark = ShieldMark.Check,
    markColor: Color = Color(0xFF070B14),
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        fun x(v: Float) = v / 48f * w
        fun y(v: Float) = v / 48f * h

        val shield = Path().apply {
            moveTo(x(24f), y(4f))
            lineTo(x(40f), y(10f))
            lineTo(x(40f), y(24f))
            cubicTo(x(40f), y(34f), x(33f), y(41f), x(24f), y(45f))
            cubicTo(x(15f), y(41f), x(8f), y(34f), x(8f), y(24f))
            lineTo(x(8f), y(10f))
            close()
        }
        drawPath(shield, color)

        val stroke = Stroke(width = x(3.6f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (mark) {
            ShieldMark.Check -> {
                val check = Path().apply {
                    moveTo(x(16f), y(24.5f))
                    lineTo(x(21.5f), y(30f))
                    lineTo(x(32f), y(18.5f))
                }
                drawPath(check, markColor, style = stroke)
            }
            ShieldMark.Alert -> {
                drawLine(markColor, Offset(x(24f), y(15f)), Offset(x(24f), y(26.5f)), strokeWidth = x(3.8f), cap = StrokeCap.Round)
                drawCircle(markColor, radius = x(2.2f), center = Offset(x(24f), y(32.5f)))
            }
            ShieldMark.None -> Unit
        }
    }
}
