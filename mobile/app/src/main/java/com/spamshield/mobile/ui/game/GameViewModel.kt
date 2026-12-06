package com.spamshield.mobile.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spamshield.mobile.data.AppSettings
import com.spamshield.mobile.data.DemoCache
import com.spamshield.mobile.data.ScanRepository
import com.spamshield.mobile.data.ScanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val ROUND_SIZE = 10

data class Answer(val saidScam: Boolean, val correct: Boolean, val pointsEarned: Int)

sealed interface AiCheck {
    object Idle : AiCheck
    object Loading : AiCheck
    data class Done(val result: ScanResult) : AiCheck
    data class Failed(val message: String) : AiCheck
}

data class GameState(
    val deck: List<GameCard> = emptyList(),
    val index: Int = 0,
    val score: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val correctCount: Int = 0,
    val answer: Answer? = null,
    val ai: AiCheck = AiCheck.Idle,
) {
    val current: GameCard? get() = deck.getOrNull(index)
    val finished: Boolean get() = deck.isNotEmpty() && index >= deck.size
}

/** Holds a round of Spot the Scam. Survives rotation; a new round reshuffles the 20 cards and deals 10. */
class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = ScanRepository(AppSettings(app), DemoCache(app))

    private val _state = MutableStateFlow(newRound())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private fun newRound() = GameState(deck = GameData.cards.shuffled().take(ROUND_SIZE))

    fun playAgain() {
        _state.value = newRound()
    }

    /** [saidScam] is true when the player swiped left / tapped "Scam". */
    fun answer(saidScam: Boolean) {
        _state.update { s ->
            val card = s.current ?: return@update s
            if (s.answer != null) return@update s
            val correct = saidScam == card.isScam
            val newStreak = if (correct) s.streak + 1 else 0
            // 10 points per correct answer, plus 2 bonus points for each answer in a streak (capped at +10).
            val points = if (correct) 10 + minOf(newStreak - 1, 5) * 2 else 0
            s.copy(
                score = s.score + points,
                streak = newStreak,
                bestStreak = maxOf(s.bestStreak, newStreak),
                correctCount = s.correctCount + if (correct) 1 else 0,
                answer = Answer(saidScam, correct, points),
                ai = AiCheck.Idle,
            )
        }
    }

    fun next() {
        _state.update { it.copy(index = it.index + 1, answer = null, ai = AiCheck.Idle) }
    }

    /** After answering, the player can ask the real SpamShield model what it thinks of the card. */
    fun askAi() {
        val card = _state.value.current ?: return
        if (_state.value.ai is AiCheck.Loading) return
        _state.update { it.copy(ai = AiCheck.Loading) }
        viewModelScope.launch {
            val result = try {
                AiCheck.Done(repository.scan(card.text))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AiCheck.Failed("Couldn't reach the SpamShield server.")
            }
            // Ignore the answer if the player already moved to the next card.
            _state.update { s -> if (s.current?.id == card.id) s.copy(ai = result) else s }
        }
    }
}
