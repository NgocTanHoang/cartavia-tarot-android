package com.cartavia.app.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TarotAssetDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    suspend fun loadDeck(): TarotDeckDto = withContext(Dispatchers.IO) {
        val rawJson = context.assets.open(ASSET_PATH)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        json.decodeFromString<TarotDeckDto>(rawJson)
    }

    private companion object {
        const val ASSET_PATH = "tarot/tarot_cards_vi.json"
    }
}
