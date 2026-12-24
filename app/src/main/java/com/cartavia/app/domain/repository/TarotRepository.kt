package com.cartavia.app.domain.repository

import com.cartavia.app.core.util.ResultState
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import kotlinx.coroutines.flow.Flow

interface TarotRepository {
    fun observeDeck(): Flow<ResultState<List<TarotCard>>>
    suspend fun getDeck(): List<TarotCard>
    suspend fun getCardById(id: String): TarotCard?
    suspend fun getKnowledgeBase(): TarotKnowledgeBase = TarotKnowledgeBase()
}
