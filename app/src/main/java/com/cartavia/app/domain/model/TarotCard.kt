package com.cartavia.app.domain.model

enum class Arcana {
    MAJOR,
    MINOR
}

enum class Suit {
    NONE,
    WANDS,
    CUPS,
    SWORDS,
    PENTACLES
}

enum class CardOrientation {
    UPRIGHT,
    REVERSED
}

data class CardValence(
    val upright: Float,
    val reversed: Float
)

data class CardKeywords(
    val upright: List<String>,
    val reversed: List<String>
)

data class CardMeaningSet(
    val general: String,
    val love: String,
    val career: String,
    val suggestedAction: String,
    val reflectionPrompt: String,
    val keywordsVi: List<String> = emptyList(),
    val coreMeaningVariants: List<String> = emptyList(),
    val emotionalState: String = "",
    val strengths: List<String> = emptyList(),
    val challenges: List<String> = emptyList(),
    val doNotApplyWhen: List<String> = emptyList()
)

data class CardPositionNuances(
    val past: String = "",
    val present: String = "",
    val future: String = "",
    val advice: String = "",
    val challenge: String = ""
)

data class CardDomains(
    val love: String = "",
    val career: String = "",
    val family: String = "",
    val personalGrowth: String = "",
    val wellbeing: String = ""
)

data class TarotCard(
    val id: String,
    val cardNumber: Int,
    val romanNumeral: String,
    val nameEn: String,
    val nameVi: String,
    val arcana: Arcana,
    val suit: Suit,
    val element: String,
    val imagePath: String,
    val thumbnailPath: String,
    val valence: CardValence,
    val keywords: CardKeywords,
    val symbolism: String,
    val upright: CardMeaningSet,
    val reversed: CardMeaningSet,
    val symbolismList: List<String> = emptyList(),
    val positionNuances: CardPositionNuances = CardPositionNuances(),
    val domains: CardDomains = CardDomains(),
    val reflectionQuestions: List<String> = emptyList()
)

data class DrawnCard(
    val card: TarotCard,
    val orientation: CardOrientation
) {
    fun activeValence(): Float = when (orientation) {
        CardOrientation.UPRIGHT -> card.valence.upright
        CardOrientation.REVERSED -> card.valence.reversed
    }

    fun activeKeywords(): List<String> = when (orientation) {
        CardOrientation.UPRIGHT -> card.keywords.upright
        CardOrientation.REVERSED -> card.keywords.reversed
    }

    fun activeMeaning(): CardMeaningSet = when (orientation) {
        CardOrientation.UPRIGHT -> card.upright
        CardOrientation.REVERSED -> card.reversed
    }
}
