package com.spamshield.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import kotlin.math.max

/**
 * A small wrapping row: children are placed left to right and flow onto a new line when they run out of
 * width. (Compose 1.1 has no built-in FlowRow, so this is a minimal custom layout.)
 * Only the `spacing` of the arrangements is used, e.g. `Arrangement.spacedBy(8.dp)`.
 */
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val hGap = horizontalArrangement.spacing.roundToPx()
        val vGap = verticalArrangement.spacing.roundToPx()
        val loose = Constraints(maxWidth = constraints.maxWidth)
        val placeables = measurables.map { it.measure(loose) }

        // Break the children into lines.
        val lines = mutableListOf<MutableList<Placeable>>()
        var current = mutableListOf<Placeable>()
        var currentWidth = 0
        for (p in placeables) {
            val needed = if (current.isEmpty()) p.width else currentWidth + hGap + p.width
            if (current.isNotEmpty() && needed > constraints.maxWidth) {
                lines += current
                current = mutableListOf()
                currentWidth = 0
            }
            currentWidth = if (current.isEmpty()) p.width else currentWidth + hGap + p.width
            current += p
        }
        if (current.isNotEmpty()) lines += current

        val lineHeights = lines.map { line -> line.maxOf { it.height } }
        val height = lineHeights.sum() + vGap * max(lines.size - 1, 0)
        val width = lines.maxOfOrNull { line -> line.sumOf { it.width } + hGap * (line.size - 1) } ?: 0

        layout(
            width = width.coerceIn(constraints.minWidth, constraints.maxWidth),
            height = height.coerceIn(constraints.minHeight, constraints.maxHeight),
        ) {
            var y = 0
            lines.forEachIndexed { i, line ->
                var x = 0
                line.forEach { p ->
                    p.placeRelative(x, y)
                    x += p.width + hGap
                }
                y += lineHeights[i] + vGap
            }
        }
    }
}
