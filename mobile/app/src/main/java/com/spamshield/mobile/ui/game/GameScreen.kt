package com.spamshield.mobile.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import com.spamshield.mobile.ui.components.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spamshield.mobile.ui.theme.SsColors
import com.spamshield.mobile.ui.theme.riskColor
import com.spamshield.mobile.ui.theme.riskTitle
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** "Spot the Scam": swipe left for scam, right for safe, then learn the tells. Works fully offline. */
@Composable
fun GameScreen(viewModel: GameViewModel) {
    val state by viewModel.state.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (state.finished) {
            SummaryPanel(state, onPlayAgain = viewModel::playAgain)
        } else {
            val card = state.current ?: return@Column
            ScoreBar(state)
            Text(
                "Is this text a scam?",
                color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 14.dp),
            )

            if (state.answer == null) {
                SwipeCard(card = card, onDecision = viewModel::answer)
            } else {
                MessageBubble(card, modifier = Modifier.padding(top = 14.dp))
                ResultPanel(state, card, onAskAi = viewModel::askAi, onNext = viewModel::next)
            }
        }
    }
}

@Composable
private fun ScoreBar(state: GameState) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Stat("ROUND", "${minOf(state.index + 1, ROUND_SIZE)}/${state.deck.size}")
        Stat("SCORE", state.score.toString(), SsColors.Cyan)
        Stat("STREAK", if (state.streak > 0) "x${state.streak}" else "-", if (state.streak >= 3) SsColors.Elevated else SsColors.OnSurface)
        Stat("BEST", if (state.bestStreak > 0) "x${state.bestStreak}" else "-")
    }
}

@Composable
private fun Stat(label: String, value: String, valueColor: Color = SsColors.OnSurface) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = SsColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value, color = valueColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------------------------
// Swipe card
// ---------------------------------------------------------------------------------------------

@Composable
private fun SwipeCard(card: GameCard, onDecision: (saidScam: Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val threshold = with(density) { 110.dp.toPx() }
    val flyDistance = with(density) { 600.dp.toPx() }

    // Keyed on the card so every new card starts centered.
    val offsetX = remember(card.id) { Animatable(0f) }

    fun decide(saidScam: Boolean) {
        scope.launch {
            offsetX.animateTo(if (saidScam) -flyDistance else flyDistance, tween(220))
            onDecision(saidScam)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .rotate(offsetX.value / 28f)
                .pointerInput(card.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value <= -threshold -> decide(true)
                                    offsetX.value >= threshold -> decide(false)
                                    else -> offsetX.animateTo(0f, spring(dampingRatio = 0.6f))
                                }
                            }
                        },
                        onDragCancel = { scope.launch { offsetX.animateTo(0f, spring()) } },
                    ) { change, dragAmount ->
                        change.consumeAllChanges()
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                    }
                },
        ) {
            MessageBubble(card)

            // "SCAM" / "SAFE" stamps fade in as the card is dragged.
            val pull = (abs(offsetX.value) / threshold).coerceIn(0f, 1f)
            if (offsetX.value < 0f) {
                Stamp("SCAM", SsColors.Critical, Modifier.align(Alignment.TopEnd).padding(16.dp).alpha(pull))
            } else if (offsetX.value > 0f) {
                Stamp("SAFE", SsColors.Safe, Modifier.align(Alignment.TopStart).padding(16.dp).alpha(pull))
            }
        }

        Text(
            "Swipe left for scam, right for safe",
            color = SsColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp),
        )

        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { decide(true) },
                modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Critical, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Scam", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            Button(
                onClick = { decide(false) },
                modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Safe, contentColor = SsColors.Background),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Safe", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        }
    }
}

@Composable
private fun Stamp(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(3.dp, color),
        modifier = modifier.rotate(if (text == "SCAM") 12f else -12f),
    ) {
        Text(text, color = color, fontSize = 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
    }
}

@Composable
private fun MessageBubble(card: GameCard, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SsColors.Surface,
        border = BorderStroke(1.dp, SsColors.Outline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(card.sender, color = SsColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Surface(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
                color = SsColors.SurfaceHigh,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(
                    card.text,
                    color = SsColors.OnSurface, fontSize = 16.sp, lineHeight = 24.sp,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// After answering
// ---------------------------------------------------------------------------------------------

@Composable
private fun ResultPanel(state: GameState, card: GameCard, onAskAi: () -> Unit, onNext: () -> Unit) {
    val answer = state.answer ?: return
    val color = if (answer.correct) SsColors.Safe else SsColors.Critical

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                if (answer.correct) "Correct! +${answer.pointsEarned}" else "Not quite",
                color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                if (card.isScam) "This one was a SCAM." else "This one was SAFE.",
                color = SsColors.OnSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(card.why, color = SsColors.OnSurface, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 10.dp))

            Text(
                if (card.isScam) "THE TELLS" else "WHY IT'S FINE",
                color = SsColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp,
                modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                card.tells.forEach { tell ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SsColors.SurfaceHigh,
                        border = BorderStroke(1.dp, SsColors.Outline),
                    ) { Text(tell, color = SsColors.OnSurface, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                }
            }

            AiLine(state, onAskAi)

            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(50.dp),
                colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Cyan, contentColor = SsColors.Background),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(if (state.index + 1 >= state.deck.size) "See my results" else "Next message", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Lets the player compare their instinct with the real SpamShield model. */
@Composable
private fun AiLine(state: GameState, onAskAi: () -> Unit) {
    Column(Modifier.padding(top = 14.dp)) {
        when (val ai = state.ai) {
            AiCheck.Idle -> OutlinedButton(
                onClick = onAskAi,
                border = BorderStroke(1.dp, SsColors.Cyan.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(12.dp),
            ) { Text("What does SpamShield AI say?", color = SsColors.Cyan) }

            AiCheck.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = SsColors.Cyan, strokeWidth = 2.dp, modifier = Modifier.height(18.dp))
                Text("  Asking the models...", color = SsColors.Muted, fontSize = 13.sp)
            }

            is AiCheck.Failed -> Text(ai.message, color = SsColors.Muted, fontSize = 13.sp)

            is AiCheck.Done -> {
                val p = ai.result.prediction
                Text(
                    "SpamShield AI: ${riskTitle(p.riskLevel)} (${(p.spamProbability * 100).roundToInt()}% spam)",
                    color = riskColor(p.riskLevel), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                )
                val agrees = p.isSpam == state.current?.isScam
                Text(
                    if (agrees) "The model agrees with the answer." else "The model disagrees here. No detector is perfect, which is why you still matter.",
                    color = SsColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// End of round
// ---------------------------------------------------------------------------------------------

@Composable
private fun SummaryPanel(state: GameState, onPlayAgain: () -> Unit) {
    val total = state.deck.size
    val accuracy = if (total == 0) 0 else (state.correctCount * 100f / total).roundToInt()
    val (title, blurb) = when {
        state.correctCount >= total - 1 -> "Scam Slayer" to "Almost nothing gets past you."
        state.correctCount >= (total * 0.7f).roundToInt() -> "Sharp Eye" to "You catch most of them. Watch the tricky ones."
        state.correctCount >= (total * 0.5f).roundToInt() -> "Getting Warmer" to "Look for links, urgency and requests for money."
        else -> "Easy Target" to "Scammers count on this. Play again to train your instincts."
    }

    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("ROUND COMPLETE", color = SsColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Text(title, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp))
        Text(blurb, color = SsColors.Muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SsColors.Surface,
            border = BorderStroke(1.dp, SsColors.Outline),
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("SCORE", state.score.toString(), SsColors.Cyan)
                Stat("CORRECT", "${state.correctCount}/$total")
                Stat("ACCURACY", "$accuracy%")
                Stat("BEST STREAK", "x${state.bestStreak}", SsColors.Elevated)
            }
        }

        Text(
            "Tip: the AI looks at the same clues you just learned: links, urgency, money, and impersonation.",
            color = SsColors.Muted, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 18.sp,
            modifier = Modifier.padding(top = 16.dp, start = 12.dp, end = 12.dp),
        )

        Button(
            onClick = onPlayAgain,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(52.dp),
            colors = ButtonDefaults.buttonColors(backgroundColor = SsColors.Cyan, contentColor = SsColors.Background),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Play again", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
    }
}
