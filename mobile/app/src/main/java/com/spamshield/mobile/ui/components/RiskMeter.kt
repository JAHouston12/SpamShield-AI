package com.spamshield.mobile.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spamshield.mobile.ui.theme.SsColors
import com.spamshield.mobile.ui.theme.riskColor
import kotlin.math.roundToInt

/**
 * Half-circle gauge that sweeps from 0 to the spam probability when it first appears.
 * The fill color follows the backend's four risk bands (safe, suspicious, high, critical).
 */
@Composable
fun RiskMeter(
    probability: Double,
    riskLevel: String,
    modifier: Modifier = Modifier,
) {
    var target by remember { mutableStateOf(0f) }
    LaunchedEffect(probability) { target = probability.toFloat().coerceIn(0f, 1f) }
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
    )
    val color = riskColor(riskLevel)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 22.dp.toPx()
            val diameter = size.width.coerceAtMost(size.height * 2f) - stroke
            val topLeft = Offset((size.width - diameter) / 2f, stroke / 2f)
            val arcSize = Size(diameter, diameter)

            // Empty track behind the animated fill.
            drawArc(
                color = SsColors.SurfaceHigh,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f * animated,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
            Text(
                text = "${(animated * 100).roundToInt()}%",
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(text = "chance this is spam", color = SsColors.Muted, fontSize = 12.sp)
        }
    }
}
