package com.cartavia.app.data.local

import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TarotDeckDto(
    @SerialName("schema_version")
    val schemaVersion: String,
    @SerialName("deck_id")
    val deckId: String,
    val language: String,
    val cards: List<TarotCardDto>
)

@Serializable
data class CardValenceDto(
    val upright: Float,
    val reversed: Float
) {
    fun toDomain(): CardValence = CardValence(upright = upright, reversed = reversed)
}

@Serializable
data class CardKeywordsDto(
    val upright: List<String>,
    val reversed: List<String>
) {
    fun toDomain(): CardKeywords = CardKeywords(upright = upright, reversed = reversed)
}

@Serializable
data class CardMeaningSetDto(
    val general: String,
    val love: String,
    val career: String,
    @SerialName("suggested_action")
    val suggestedAction: String,
    @SerialName("reflection_prompt")
    val reflectionPrompt: String
) {
    fun toDomain(): CardMeaningSet = CardMeaningSet(
        general = general,
        love = love,
        career = career,
        suggestedAction = suggestedAction,
        reflectionPrompt = reflectionPrompt
    )
}

@Serializable
data class TarotCardDto(
    val id: String,
    @SerialName("card_number")
    val cardNumber: Int,
    @SerialName("roman_numeral")
    val romanNumeral: String,
    @SerialName("name_en")
    val nameEn: String,
    @SerialName("name_vi")
    val nameVi: String,
    val arcana: String,
    val suit: String,
    val element: String,
    @SerialName("image_path")
    val imagePath: String,
    @SerialName("thumbnail_path")
    val thumbnailPath: String,
    val valence: CardValenceDto,
    val keywords: CardKeywordsDto,
    val symbolism: String,
    val upright: CardMeaningSetDto,
    val reversed: CardMeaningSetDto
) {
    fun toDomain(): TarotCard = TarotCard(
        id = id,
        cardNumber = cardNumber,
        romanNumeral = romanNumeral,
        nameEn = nameEn,
        nameVi = nameVi,
        arcana = Arcana.valueOf(arcana.uppercase()),
        suit = Suit.valueOf(suit.uppercase()),
        element = element,
        imagePath = imagePath,
        thumbnailPath = thumbnailPath,
        valence = valence.toDomain(),
        keywords = keywords.toDomain(),
        symbolism = symbolism,
        upright = upright.toDomain(),
        reversed = reversed.toDomain()
    )
}
