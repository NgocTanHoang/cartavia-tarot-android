package com.cartavia.app.data.local

import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardDomains
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardPositionNuances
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
    val reflectionPrompt: String,
    @SerialName("keywords_vi")
    val keywordsVi: List<String> = emptyList(),
    @SerialName("core_meaning_variants")
    val coreMeaningVariants: List<String> = emptyList(),
    @SerialName("emotional_state")
    val emotionalState: String = "",
    val strengths: List<String> = emptyList(),
    val challenges: List<String> = emptyList(),
    @SerialName("do_not_apply_when")
    val doNotApplyWhen: List<String> = emptyList()
) {
    fun toDomain(): CardMeaningSet = CardMeaningSet(
        general = general,
        love = love,
        career = career,
        suggestedAction = suggestedAction,
        reflectionPrompt = reflectionPrompt,
        keywordsVi = keywordsVi,
        coreMeaningVariants = coreMeaningVariants,
        emotionalState = emotionalState,
        strengths = strengths,
        challenges = challenges,
        doNotApplyWhen = doNotApplyWhen
    )
}

@Serializable
data class CardPositionNuancesDto(
    val past: String = "",
    val present: String = "",
    val future: String = "",
    val advice: String = "",
    val challenge: String = ""
) {
    fun toDomain(): CardPositionNuances = CardPositionNuances(
        past = past,
        present = present,
        future = future,
        advice = advice,
        challenge = challenge
    )
}

@Serializable
data class CardDomainsDto(
    val love: String = "",
    val career: String = "",
    val family: String = "",
    @SerialName("personal_growth")
    val personalGrowth: String = "",
    val wellbeing: String = ""
) {
    fun toDomain(): CardDomains = CardDomains(
        love = love,
        career = career,
        family = family,
        personalGrowth = personalGrowth,
        wellbeing = wellbeing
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
    val reversed: CardMeaningSetDto,
    @SerialName("symbolism_list")
    val symbolismList: List<String> = emptyList(),
    @SerialName("position_nuances")
    val positionNuances: CardPositionNuancesDto = CardPositionNuancesDto(),
    val domains: CardDomainsDto = CardDomainsDto(),
    @SerialName("reflection_questions")
    val reflectionQuestions: List<String> = emptyList()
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
        reversed = reversed.toDomain(),
        symbolismList = symbolismList,
        positionNuances = positionNuances.toDomain(),
        domains = domains.toDomain(),
        reflectionQuestions = reflectionQuestions
    )
}
