package com.cartavia.app.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface CartaviaDestination {
    @Serializable
    data object TermsGate : CartaviaDestination

    @Serializable
    data object Home : CartaviaDestination

    @Serializable
    data object Library : CartaviaDestination

    @Serializable
    data class CardDetail(val cardId: String) : CartaviaDestination

    @Serializable
    data object ReadingGraph : CartaviaDestination

    @Serializable
    data object SpreadSelection : CartaviaDestination

    @Serializable
    data class QuestionInput(val preselectedOneCard: Boolean = false) : CartaviaDestination

    @Serializable
    data object PauseAndBreathe : CartaviaDestination

    @Serializable
    data object ShuffleAndDraw : CartaviaDestination

    @Serializable
    data object CardReveal : CartaviaDestination

    @Serializable
    data object ReadingResult : CartaviaDestination

    @Serializable
    data object Journal : CartaviaDestination

    @Serializable
    data class JournalDetail(val entryId: Long) : CartaviaDestination

    @Serializable
    data object CrisisSupport : CartaviaDestination

    @Serializable
    data object Settings : CartaviaDestination

    @Serializable
    data object LegalReview : CartaviaDestination
}
