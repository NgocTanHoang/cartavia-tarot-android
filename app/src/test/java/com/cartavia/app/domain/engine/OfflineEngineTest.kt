package com.cartavia.app.domain.engine

import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.DeckScope
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.EnergyTrajectory
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import com.cartavia.app.domain.model.TarotCard
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.SecureRandom

class OfflineEngineTest {

    private val fool = sampleCard("major_00", 0, "0", "The Fool", "Kẻ Khờ", 0.8f, -0.4f)
    private val magician = sampleCard("major_01", 1, "I", "The Magician", "Nhà Ảo Thuật", 0.9f, -0.5f)
    private val highPriestess = sampleCard("major_02", 2, "II", "The High Priestess", "Nữ Tu Tối Cao", 0.4f, -0.3f)
    private val star = sampleCard("major_17", 17, "XVII", "The Star", "Ngôi Sao", 0.9f, -0.3f)

    private val emperor = sampleCard("major_04", 4, "IV", "The Emperor", "Hoàng Đế", 0.7f, -0.4f)
    private val minorWands = sampleCard(
        "wands_01", 1, "1", "Ace of Wands", "Át Gậy", 0.8f, -0.2f,
        arcana = Arcana.MINOR, suit = Suit.WANDS
    )

    private val prototypeCards = listOf(fool, magician, highPriestess, star, emperor, minorWands)

    @Test
    fun `shuffleAndDraw returns exact unique count using SecureRandom`() {
        val engine = DefaultShuffleEngine(SecureRandom())
        val drawn = engine.shuffleAndDraw(prototypeCards, count = 3, allowReversed = true)

        assertEquals(3, drawn.size)
        assertEquals(3, drawn.map { it.card.id }.distinct().size)
    }

    @Test
    fun `shuffleAndDraw respects allowReversed false`() {
        val engine = DefaultShuffleEngine(SecureRandom())
        val drawn = engine.shuffleAndDraw(prototypeCards, count = 4, allowReversed = false)

        assertTrue(drawn.all { it.orientation == CardOrientation.UPRIGHT })
    }

    @Test
    fun `negative past to positive star triggers ASCENDING_RECOVERY synthesis`() {
        val spreadEngine = DefaultSpreadEngine()
        val interpretationEngine = DefaultOfflineInterpretationEngine()
        val spread = spreadEngine.getSpread(SpreadType.THREE_CARD_FLOW)

        val drawn = listOf(
            DrawnCard(card = fool, orientation = CardOrientation.REVERSED),
            DrawnCard(card = highPriestess, orientation = CardOrientation.UPRIGHT),
            DrawnCard(card = star, orientation = CardOrientation.UPRIGHT)
        )

        val result = interpretationEngine.interpret(
            spread = spread,
            drawnCards = drawn,
            focus = ReadingFocus.LOVE
        )

        assertEquals(EnergyTrajectory.ASCENDING_RECOVERY, result.energyTrajectory)
        assertTrue(result.valenceDelta > 1.0f)
        assertTrue(result.overallSynthesis.contains("chuyển dịch từ bất định sang phục hồi"))
        assertTrue(result.reflections.first().focusedMeaningVi.contains("Reversed love"))
        assertTrue(result.reflections.first().suggestedActionVi.contains("Reversed action"))
        assertEquals(3, result.journalPromptsVi.size)
    }

    @Test
    fun `one-card, three-card advice, and five-card cross produce distinct spread syntheses`() {
        val spreadEngine = DefaultSpreadEngine()
        val interpreter = OfflineCompositionalInterpreter()

        val oneCard = interpreter.interpret(
            spreadEngine.getSpread(SpreadType.DAILY_REFLECTION),
            listOf(DrawnCard(fool, CardOrientation.UPRIGHT)),
            ReadingFocus.GENERAL
        )
        val situationAdvice = interpreter.interpret(
            spreadEngine.getSpread(SpreadType.MIND_BODY_SPIRIT),
            listOf(
                DrawnCard(fool, CardOrientation.UPRIGHT),
                DrawnCard(highPriestess, CardOrientation.REVERSED),
                DrawnCard(star, CardOrientation.UPRIGHT)
            ),
            ReadingFocus.CAREER
        )
        val fiveCard = interpreter.interpret(
            spreadEngine.getSpread(SpreadType.FIVE_CARD_CROSS),
            listOf(fool, magician, highPriestess, emperor, star).map {
                DrawnCard(it, CardOrientation.UPRIGHT)
            },
            ReadingFocus.GENERAL
        )

        assertTrue(oneCard.overallSynthesis.contains("The Fool"))
        assertTrue(situationAdvice.overallSynthesis.contains("The Star"))
        assertTrue(fiveCard.overallSynthesis.contains("Five-Card Cross"))
        assertTrue(fiveCard.overallSynthesis.contains("\n\n"))
        assertEquals(5, fiveCard.reflections.size)
    }

    @Test
    fun `emotional probe options tailor synthesis opening without altering card reflections`() {
        val spreadEngine = DefaultSpreadEngine()
        val interpreter = OfflineCompositionalInterpreter()
        val spread = spreadEngine.getSpread(SpreadType.DAILY_REFLECTION)
        val drawn = listOf(DrawnCard(fool, CardOrientation.UPRIGHT))

        val baseline = interpreter.interpret(spread, drawn, ReadingFocus.GENERAL, emotionalProbe = null)
        val mist = interpreter.interpret(spread, drawn, ReadingFocus.GENERAL, emotionalProbe = EmotionalProbeOption.MIST_IVORY)
        val bordeaux = interpreter.interpret(spread, drawn, ReadingFocus.GENERAL, emotionalProbe = EmotionalProbeOption.DEEP_BORDEAUX)
        val comfort = interpreter.interpret(spread, drawn, ReadingFocus.GENERAL, emotionalProbe = EmotionalProbeOption.NEEDING_COMFORT)

        assertFalse(baseline.overallSynthesis.contains("Sương sớm tĩnh lặng"))
        assertTrue(mist.overallSynthesis.contains("Sương sớm tĩnh lặng"))
        assertTrue(bordeaux.overallSynthesis.contains("Đỏ rượu trầm ấm"))
        assertTrue(comfort.overallSynthesis.contains("Hơi chùng xuống, cần vỗ về"))
        assertEquals(baseline.reflections, mist.reflections)
        assertEquals(baseline.reflections, comfort.reflections)
    }

    @Test
    fun `majority reversed vs majority upright produces distinct energy balance observation`() {
        val spread = DefaultSpreadEngine().getSpread(SpreadType.THREE_CARD_FLOW)
        val interpreter = OfflineCompositionalInterpreter()

        val mostlyReversed = interpreter.interpret(
            spread = spread,
            drawnCards = listOf(
                DrawnCard(fool, CardOrientation.REVERSED),
                DrawnCard(magician, CardOrientation.REVERSED),
                DrawnCard(star, CardOrientation.UPRIGHT)
            ),
            focus = ReadingFocus.GENERAL
        )
        val mostlyUpright = interpreter.interpret(
            spread = spread,
            drawnCards = listOf(
                DrawnCard(fool, CardOrientation.UPRIGHT),
                DrawnCard(magician, CardOrientation.UPRIGHT),
                DrawnCard(star, CardOrientation.REVERSED)
            ),
            focus = ReadingFocus.GENERAL
        )

        assertTrue(mostlyReversed.overallSynthesis.contains("2/3 lá Reversed"))
        assertTrue(mostlyUpright.overallSynthesis.contains("2/3 lá Upright"))
    }

    @Test
    fun `DeckScope MAJOR_ARCANA_ONLY excludes Minor Arcana cards`() {
        val engine = DefaultShuffleEngine(SecureRandom())
        val drawn = engine.shuffleAndDraw(
            deck = prototypeCards,
            count = 5,
            deckScope = DeckScope.MAJOR_ARCANA_ONLY
        )
        assertEquals(5, drawn.size)
        assertTrue(drawn.all { it.card.arcana == Arcana.MAJOR })
        assertEquals(5, drawn.map { it.card.id }.distinct().size)
    }

    @Test
    fun `full 78 card dataset passes schema, valence, and 156 suggested_action safety rules`() {
        val candidates = listOf(
            File("src/main/assets/tarot/tarot_cards_vi.json"),
            File("app/src/main/assets/tarot/tarot_cards_vi.json")
        )
        val jsonFile = candidates.firstOrNull { it.exists() }
            ?: error("tarot_cards_vi.json not found in test working directory")

        val json = Json { ignoreUnknownKeys = false }
        val deck = json.decodeFromString<TarotDeckDto>(jsonFile.readText(Charsets.UTF_8))
        val cards = deck.cards.map { it.toDomain() }

        assertEquals(78, cards.size)
        assertEquals(78, cards.map { it.id }.distinct().size)
        assertEquals(22, cards.count { it.arcana == Arcana.MAJOR })
        assertEquals(56, cards.count { it.arcana == Arcana.MINOR })
        assertEquals(14, cards.count { it.suit == Suit.WANDS })
        assertEquals(14, cards.count { it.suit == Suit.CUPS })
        assertEquals(14, cards.count { it.suit == Suit.SWORDS })
        assertEquals(14, cards.count { it.suit == Suit.PENTACLES })

        val forbidden = listOf(
            "bạn phải", "bắt buộc", "đừng bao giờ",
            "chắc chắn sẽ", "vận hạn đã định", "vũ trụ đã an bài"
        )

        cards.forEach { card ->
            assertTrue(card.nameVi.isNotBlank())
            assertTrue(card.nameEn.isNotBlank())
            assertTrue(card.symbolism.isNotBlank())
            assertTrue(card.imagePath.endsWith("${card.id}.webp"))
            assertTrue(card.thumbnailPath.endsWith("${card.id}.webp"))
            assertTrue(card.valence.upright in -1.0f..1.0f)
            assertTrue(card.valence.reversed in -1.0f..1.0f)

            listOf(card.upright, card.reversed).forEach { set ->
                assertTrue(set.general.isNotBlank())
                assertTrue(set.love.isNotBlank())
                assertTrue(set.career.isNotBlank())
                assertTrue(set.reflectionPrompt.isNotBlank())
                val words = set.suggestedAction.trim().split(Regex("\\s+")).size
                assertTrue(
                    "Card ${card.id} suggested_action word count=$words outside 25..40",
                    words in 25..40
                )
                val lower = set.suggestedAction.lowercase()
                forbidden.forEach { bad ->
                    assertFalse("Forbidden phrase '$bad' in ${card.id}", lower.contains(bad))
                }
            }
        }
    }

    private fun sampleCard(
        id: String,
        number: Int,
        roman: String,
        nameEn: String,
        nameVi: String,
        uprightValence: Float,
        reversedValence: Float,
        arcana: Arcana = Arcana.MAJOR,
        suit: Suit = Suit.NONE
    ): TarotCard = TarotCard(
        id = id,
        cardNumber = number,
        romanNumeral = roman,
        nameEn = nameEn,
        nameVi = nameVi,
        arcana = arcana,
        suit = suit,
        element = "AIR",
        imagePath = "tarot/full/$id.webp",
        thumbnailPath = "tarot/thumbnails/$id.webp",
        valence = CardValence(upright = uprightValence, reversed = reversedValence),
        keywords = CardKeywords(
            upright = listOf("Tỉnh thức"),
            reversed = listOf("Tạm dừng")
        ),
        symbolism = "Biểu tượng $nameVi",
        upright = CardMeaningSet(
            general = "Upright general $nameVi",
            love = "Upright love $nameVi",
            career = "Upright career $nameVi",
            suggestedAction = "Upright action $nameVi",
            reflectionPrompt = "Upright prompt $nameVi?"
        ),
        reversed = CardMeaningSet(
            general = "Reversed general $nameVi",
            love = "Reversed love $nameVi",
            career = "Reversed career $nameVi",
            suggestedAction = "Reversed action $nameVi",
            reflectionPrompt = "Reversed prompt $nameVi?"
        )
    )
}
