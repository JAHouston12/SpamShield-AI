package com.spamshield.mobile.ui.scan

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spamshield.mobile.data.ScanResult
import com.spamshield.mobile.data.Source
import com.spamshield.mobile.ui.components.EvidenceBars
import com.spamshield.mobile.ui.components.MarkedUpMessage
import com.spamshield.mobile.ui.components.RiskMeter
import com.spamshield.mobile.ui.components.SectionTitle
import com.spamshield.mobile.ui.components.ShieldIcon
import com.spamshield.mobile.ui.components.ShieldMark
import com.spamshield.mobile.ui.components.SignalChips
import com.spamshield.mobile.ui.theme.SsColors
import com.spamshield.mobile.ui.theme.riskColor
import com.spamshield.mobile.ui.theme.riskTitle

/** The "why" card: verdict, risk gauge, marked-up message, red flags and word-level evidence. */
@Composable
fun VerdictCard(
    result: ScanResult,
    onConveneJury: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = result.prediction
    val color = riskColor(p.riskLevel)
    val context = LocalContext.current

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        backgroundColor = SsColors.Surface,
        elevation = 0.dp,
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShieldIcon(
                    color = color,
                    size = 52.dp,
                    mark = if (p.isSpam) ShieldMark.Alert else ShieldMark.Check,
                )
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text(riskTitle(p.riskLevel), color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (p.isSpam) "Verdict: SPAM" else "Verdict: NOT SPAM",
                        color = SsColors.OnSurface,
                        fontSize = 14.sp,
                    )
                }
                SourceBadge(result.source)
            }

            RiskMeter(
                probability = p.spamProbability,
                riskLevel = p.riskLevel,
                modifier = Modifier.padding(top = 14.dp, start = 18.dp, end = 18.dp),
            )

            when (result.source) {
                Source.LIVE -> Unit
                Source.DEMO_CACHE -> Note("Showing a saved answer from the real model (server not used).")
                Source.ON_DEVICE -> Note("The server wasn't used, so this is a lightweight on-device estimate. Connect for the full 10-model analysis.")
            }

            if (p.explanation.isNotBlank()) {
                Text(
                    p.explanation,
                    color = SsColors.OnSurface,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }

            SectionTitle("Your message, marked up")
            MarkedUpMessage(text = result.text, prediction = p)

            SectionTitle("Red flags")
            SignalChips(p.signals)

            SectionTitle("Why the AI thinks so")
            EvidenceBars(p.contributions)

            Row(
                Modifier.fillMaxWidth().padding(top = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onConveneJury,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Cyan, contentColor = SsColors.Background),
                ) { Text("Convene the jury", fontWeight = FontWeight.SemiBold) }

                if (p.isSpam) {
                    OutlinedButton(
                        onClick = { reportTo7726(context, result.text) },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, SsColors.Critical.copy(alpha = 0.8f)),
                    ) { Text("Report to 7726", color = SsColors.Critical, fontWeight = FontWeight.SemiBold) }
                }
            }

            Text(
                text = buildString {
                    append(p.model.name.ifBlank { "model" })
                    append(" · ${p.mode} mode")
                    if (p.heuristicBoost != 0.0) {
                        append(" · model ${"%.0f".format(p.mlProbability * 100)}% + red-flag boost")
                    }
                    if (p.latencyMs > 0) append(" · ${"%.0f".format(p.latencyMs)} ms")
                },
                color = SsColors.Muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = SsColors.Elevated, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun SourceBadge(source: Source) {
    val (label, tint) = when (source) {
        Source.LIVE -> "LIVE" to SsColors.Safe
        Source.DEMO_CACHE -> "DEMO DATA" to SsColors.Elevated
        Source.ON_DEVICE -> "ON-DEVICE LITE" to SsColors.Cyan
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.6f)),
        modifier = Modifier.size(width = 104.dp, height = 24.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = tint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
    }
}

/**
 * 7726 ("SPAM") is the carrier / FTC short code for reporting spam texts in the US.
 * We pre-fill the message and let the user press send, so nothing is sent silently.
 */
private fun reportTo7726(context: Context, message: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:7726")).apply {
        putExtra("sms_body", message)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No SMS app found. Forward the text to 7726 manually.", Toast.LENGTH_LONG).show()
    }
}
