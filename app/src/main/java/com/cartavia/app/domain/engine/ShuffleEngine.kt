package com.cartavia.app.domain.engine

import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DeckScope
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.TarotCard
import java.security.SecureRandom
import javax.inject.Inject

interface ShuffleEngine {
    fun shuffleAndDraw(
        deck: List<TarotCard>,
        count: Int,
        allowReversed: Boolean = true,
        reversedProbability: Float = DEFAULT_REVERSED_PROBABILITY,
        deckScope: DeckScope = DeckScope.FULL_DECK
    ): List<DrawnCard>

    companion object {
        const val DEFAULT_REVERSED_PROBABILITY = 0.30f
    }
}

class DefaultShuffleEngine @Inject constructor(
    private val secureRandom: SecureRandom = SecureRandom()
) : ShuffleEngine {

    /**
     * Performs a cryptographically strong Fisher-Yates shuffle via SecureRandom.
     * Card orientation (Upright/Reversed) is computed independently before any UI animation starts.
     */
    override fun shuffleAndDraw(
        deck: List<TarotCard>,
        count: Int,
        allowReversed: Boolean,
        reversedProbability: Float,
        deckScope: DeckScope
    ): List<DrawnCard> {
        val scopedDeck = when (deckScope) {
            DeckScope.MAJOR_ARCANA_ONLY -> deck.filter { it.arcana == Arcana.MAJOR }
            DeckScope.FULL_DECK -> deck
        }
        if (scopedDeck.isEmpty() || count <= 0) return emptyList()

        val mutableDeck = scopedDeck.toMutableList()
        for (i in mutableDeck.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val temp = mutableDeck[i]
            mutableDeck[i] = mutableDeck[j]
            mutableDeck[j] = temp
        }

        val clampedProb = reversedProbability.coerceIn(0f, 1f)
        val drawCount = count.coerceAtMost(mutableDeck.size)
        return mutableDeck.take(drawCount).map { card ->
            val orientation = if (allowReversed && secureRandom.nextFloat() < clampedProb) {
                CardOrientation.REVERSED
            } else {
                CardOrientation.UPRIGHT
            }
            DrawnCard(card = card, orientation = orientation)
        }
    }
}
