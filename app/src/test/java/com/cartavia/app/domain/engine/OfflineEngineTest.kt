package com.cartavia.app.domain.engine

import com.cartavia.app.data.local.TarotDeckDto
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardKeywords
import com.cartavia.app.domain.model.CardMeaningSet
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardValence
import com.cartavia.app.domain.model.DrawnCard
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

    private val prototypeCards = listOf(fool, magician, highPriestess, star)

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
        assertTrue(result.synthesisVi.contains("chuyển dịch từ bất định sang phục hồi"))
        assertTrue(result.reflections.first().focusedMeaningVi.contains("Reversed love"))
        assertTrue(result.reflections.first().suggestedActionVi.contains("Reversed action"))
        assertEquals(3, result.journalPromptsVi.size)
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
        reversedValence: Float
    ): TarotCard = TarotCard(
        id = id,
        cardNumber = number,
        romanNumeral = roman,
        nameEn = nameEn,
        nameVi = nameVi,
        arcana = Arcana.MAJOR,
        suit = Suit.NONE,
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
