package com.cartavia.app.data.repository

import com.cartavia.app.core.util.ResultState
import com.cartavia.app.data.local.TarotAssetDataSource
import com.cartavia.app.domain.model.TarotCard
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.repository.TarotRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineTarotRepository @Inject constructor(
    private val assetDataSource: TarotAssetDataSource
) : TarotRepository {

    private val cacheMutex = Mutex()
    private var cachedCards: List<TarotCard>? = null
    private var cachedKnowledgeBase: TarotKnowledgeBase? = null

    override fun observeDeck(): Flow<ResultState<List<TarotCard>>> = flow {
        emit(ResultState.Loading)
        try {
            val cards = getDeck()
            emit(ResultState.Success(cards))
        } catch (t: Throwable) {
            emit(ResultState.Error(message = t.message ?: "Không thể tải bộ bài", throwable = t))
        }
    }

    override suspend fun getDeck(): List<TarotCard> = cacheMutex.withLock {
        cachedCards ?: assetDataSource.loadDeck().cards
            .map { it.toDomain() }
            .also { cachedCards = it }
    }

    override suspend fun getCardById(id: String): TarotCard? =
        getDeck().firstOrNull { it.id == id }

    override suspend fun getKnowledgeBase(): TarotKnowledgeBase = cacheMutex.withLock {
        cachedKnowledgeBase ?: assetDataSource.loadKnowledgeBase()
            .also { cachedKnowledgeBase = it }
    }
}
