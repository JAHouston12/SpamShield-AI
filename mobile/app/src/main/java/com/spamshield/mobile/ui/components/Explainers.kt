package com.spamshield.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spamshield.mobile.data.Contribution
import com.spamshield.mobile.data.PredictResponse
import com.spamshield.mobile.data.ThreatSignal
import com.spamshield.mobile.ui.theme.SsColors
import com.spamshield.mobile.ui.theme.severityColor
import kotlin.math.abs

// ---------------------------------------------------------------------------------------------
// Marked-up message
// ---------------------------------------------------------------------------------------------

/**
 * Marks up the original message using the API's explanation data:
 *  - words/phrases that pushed the model toward SPAM get a red background,
 *  - words that pushed toward HAM get a green background,
 *  - terms behind a detected red flag (links, "verify", "parcel"...) are underlined in the flag's color.
 */
fun buildMarkedUpMessage(text: String, prediction: PredictResponse): AnnotatedString {
    data class Mark(val start: Int, val end: Int, val style: SpanStyle)

    val marks = mutableListOf<Mark>()

    fun findAll(term: String): List<IntRange> {
        val needle = term.trim()
        if (needle.length < 2) return emptyList()
        val pattern = "(?<![\\p{L}\\p{N}])" + Regex.escape(needle) + "(?![\\p{L}\\p{N}])"
        return Regex(pattern, RegexOption.IGNORE_CASE).findAll(text).map { it.range }.toList()
    }

    // Underlines for red-flag terms first, so word backgrounds layer on top.
    prediction.signals.filter { it.detected }.forEach { signal ->
        val color = severityColor(signal.severity)
        signal.detail.split(",").map { it.trim() }.filter { it.isNotEmpty() && !it.equals("none", true) }.forEach { term ->
            findAll(term).forEach { r ->
                marks += Mark(
                    r.first, r.last + 1,
                    SpanStyle(textDecoration = TextDecoration.Underline, color = color, fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }

    prediction.contributions
        .filter { it.kind == "token" || it.kind == "bigram" }
        .forEach { c ->
            val spam = c.direction == "spam"
            val bg = if (spam) SsColors.Critical.copy(alpha = 0.30f) else SsColors.Safe.copy(alpha = 0.22f)
            findAll(c.feature).forEach { r ->
                marks += Mark(r.first, r.last + 1, SpanStyle(background = bg))
            }
        }

    return buildAnnotatedString {
        append(text)
        marks.forEach { addStyle(it.style, it.start.coerceIn(0, text.length), it.end.coerceIn(0, text.length)) }
    }
}

@Composable
fun MarkedUpMessage(text: String, prediction: PredictResponse, modifier: Modifier = Modifier) {
    val annotated = remember(text, prediction) { buildMarkedUpMessage(text, prediction) }
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SsColors.SurfaceHigh)
                .padding(14.dp),
        ) {
            Text(annotated, color = SsColors.OnSurface, fontSize = 15.sp, lineHeight = 22.sp)
        }
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(SsColors.Critical, "pushes toward spam")
            LegendDot(SsColors.Safe, "pushes toward safe")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(10.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.6f)),
        )
        Text(" $label", color = SsColors.Muted, fontSize = 11.sp)
    }
}

// ---------------------------------------------------------------------------------------------
// Red-flag chips
// ---------------------------------------------------------------------------------------------

@Composable
fun SignalChips(signals: List<ThreatSignal>, modifier: Modifier = Modifier) {
    val detected = signals.filter { it.detected }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val selected = detected.firstOrNull { it.id == selectedId }

    Column(modifier) {
        if (detected.isEmpty()) {
            Text("No red flags found in this message.", color = SsColors.Muted, fontSize = 14.sp)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                detected.forEach { signal ->
                    val color = severityColor(signal.severity)
                    val isSelected = signal.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = color.copy(alpha = if (isSelected) 0.30f else 0.14f),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedId = if (isSelected) null else signal.id },
                    ) {
                        Text(
                            signal.label,
                            color = color,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Text(
                text = if (selected != null) "${selected.label}: ${selected.detail}"
                else "Tap a flag to see what triggered it.",
                color = if (selected != null) SsColors.OnSurface else SsColors.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        val clear = signals.size - detected.size
        if (signals.isNotEmpty()) {
            Text(
                "$clear of ${signals.size} checks came back clear.",
                color = SsColors.Muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Evidence bars (SHAP contributions)
// ---------------------------------------------------------------------------------------------

@Composable
fun EvidenceBars(contributions: List<Contribution>, modifier: Modifier = Modifier) {
    val top = contributions.sortedByDescending { abs(it.contribution) }.take(6)
    if (top.isEmpty()) {
        Text("The server did not return word-level evidence for this message.", color = SsColors.Muted, fontSize = 13.sp)
        return
    }
    val maxValue = top.maxOf { abs(it.contribution) }.coerceAtLeast(1e-6)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        top.forEach { c ->
            val spam = c.direction == "spam"
            val color = if (spam) SsColors.Critical else SsColors.Safe
            val fraction = (abs(c.contribution) / maxValue).toFloat().coerceIn(0.04f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    friendlyFeature(c.feature),
                    color = SsColors.OnSurface,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(118.dp).padding(end = 8.dp),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(SsColors.SurfaceHigh),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(color),
                    )
                }
                Text(
                    (if (spam) "+" else "-") + "%.2f".format(abs(c.contribution)),
                    color = color,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(48.dp).padding(start = 8.dp),
                )
            }
        }
        Text(
            "Bars show how strongly each word or pattern moved the score (SHAP values from the model).",
            color = SsColors.Muted,
            fontSize = 11.sp,
        )
    }
}

/**
 * The API names features for data scientists ("[has URL]", "<NUM>", "call now"). This turns them into plain English.
 */
fun friendlyFeature(feature: String): String {
    val special = mapOf(
        "<URL>" to "a link",
        "<EMAIL>" to "an email address",
        "<PHONE>" to "a long number",
        "<CURRENCY>" to "a money symbol",
        "<NUM>" to "a number",
    )
    val meta = mapOf(
        "[has URL]" to "contains a link",
        "[message length]" to "message length",
        "[word count]" to "word count",
        "[digit count]" to "number of digits",
        "[uppercase ratio]" to "CAPITAL letters",
        "[exclamation marks]" to "exclamation marks",
        "[special characters]" to "special characters",
        "[currency mentions]" to "money mentions",
    )
    meta[feature]?.let { return it }
    var out = feature
    special.forEach { (token, words) -> out = out.replace(token, words) }
    return out
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = SsColors.Cyan,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = modifier.padding(top = 18.dp, bottom = 8.dp),
    )
}
