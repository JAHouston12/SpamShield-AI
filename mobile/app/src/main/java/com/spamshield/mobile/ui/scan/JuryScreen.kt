package com.spamshield.mobile.ui.scan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spamshield.mobile.data.JuryResult
import com.spamshield.mobile.data.ModelVote
import com.spamshield.mobile.data.Source
import com.spamshield.mobile.ui.theme.SsColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** "Jury of 10": every model casts its own vote, revealed one by one, then the consensus is announced. */
@Composable
fun JuryScreen(viewModel: ScanViewModel, onBack: () -> Unit) {
    val jury by viewModel.jury.collectAsState()
    val scan by viewModel.state.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, SsColors.Outline), shape = RoundedCornerShape(12.dp)) {
            Text("Back to verdict", color = SsColors.OnSurface)
        }
        Text("Jury of 10", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
        Text(
            "Ten different machine-learning models each read the message and vote on their own.",
            color = SsColors.Muted, fontSize = 14.sp, lineHeight = 20.sp,
        )

        scan.result?.let { r ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SsColors.Surface,
                border = BorderStroke(1.dp, SsColors.Outline),
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            ) {
                Text(
                    "\"${r.text}\"",
                    color = SsColors.OnSurface, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Box(Modifier.fillMaxWidth().padding(top = 18.dp)) {
            when (val s = jury) {
                JuryState.Idle, JuryState.Loading -> Column(
                    Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = SsColors.Cyan)
                    Text("Summoning the jurors...", color = SsColors.Muted, modifier = Modifier.padding(top = 12.dp))
                }
                is JuryState.Failed -> Column {
                    Text(s.message, color = SsColors.OnSurface, fontSize = 14.sp)
                    Button(
                        onClick = viewModel::convene,
                        modifier = Modifier.padding(top = 12.dp),
                        colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Cyan, contentColor = SsColors.Background),
                    ) { Text("Try again") }
                }
                is JuryState.Done -> JuryBox(s.result)
            }
        }
    }
}

@Composable
private fun JuryBox(result: JuryResult) {
    val votes = result.compare.votes
    var revealed by remember(result) { mutableStateOf(0) }

    LaunchedEffect(result) {
        revealed = 0
        for (i in votes.indices) {
            delay(330)
            revealed = i + 1
        }
    }

    Column {
        votes.chunked(2).forEachIndexed { rowIndex, pair ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEachIndexed { colIndex, vote ->
                    val index = rowIndex * 2 + colIndex
                    JurorCard(vote, visible = index < revealed, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }

        AnimatedVisibility(
            visible = votes.isNotEmpty() && revealed >= votes.size,
            enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 },
        ) {
            ConsensusBanner(result)
        }
    }
}

@Composable
private fun JurorCard(vote: ModelVote, visible: Boolean, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 300f),
    )
    val spam = vote.label == "spam"
    val color = if (spam) SsColors.Critical else SsColors.Safe

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SsColors.Surface,
        border = BorderStroke(1.dp, if (visible) color.copy(alpha = 0.6f) else SsColors.Outline),
        modifier = modifier
            .height(132.dp)
            .graphicsLayer {
                alpha = progress.coerceIn(0f, 1f)
                scaleX = 0.7f + 0.3f * progress
                scaleY = 0.7f + 0.3f * progress
            },
    ) {
        Column(
            Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials(vote.name), color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Text(
                vote.name,
                color = SsColors.OnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
            )
            Text(
                (if (spam) "SPAM " else "SAFE ") + "${(vote.spamProbability * 100).roundToInt()}%",
                color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun ConsensusBanner(result: JuryResult) {
    val c = result.compare
    val spam = c.consensus == "spam"
    val color = if (spam) SsColors.Critical else SsColors.Safe
    val safeVotes = c.total - c.spamVotes

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, color),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    ) {
        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (spam) "GUILTY: IT'S SPAM" else "NOT GUILTY: LOOKS SAFE",
                color = color, fontSize = 22.sp, fontWeight = FontWeight.Black,
            )
            Text(
                "${if (spam) c.spamVotes else safeVotes} of ${c.total} jurors agree",
                color = SsColors.OnSurface, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp),
            )

            // Split bar: red share vs green share.
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp).height(12.dp).clip(RoundedCornerShape(6.dp)),
            ) {
                if (c.spamVotes > 0) Box(Modifier.weight(c.spamVotes.toFloat()).height(12.dp).background(SsColors.Critical))
                if (safeVotes > 0) Box(Modifier.weight(safeVotes.toFloat()).height(12.dp).background(SsColors.Safe))
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${c.spamVotes} spam", color = SsColors.Critical, fontSize = 12.sp)
                Text("$safeVotes safe", color = SsColors.Safe, fontSize = 12.sp)
            }

            if (result.source != Source.LIVE) {
                Text(
                    if (result.source == Source.DEMO_CACHE) "Demo data (server not used)" else "Estimated on-device",
                    color = SsColors.Elevated, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp),
                )
            }
            Text(
                "Models can disagree. SpamShield's headline verdict uses the Random Forest plus red-flag signals; the jury shows how much consensus there is.",
                color = SsColors.Muted, fontSize = 11.sp, lineHeight = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

private fun initials(name: String): String {
    val words = name.split(" ", "-").filter { it.isNotBlank() }
    return when {
        words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
        words.size == 1 -> words[0].take(2).uppercase()
        else -> "?"
    }
}
