package com.cartavia.app.data.local

import com.cartavia.app.domain.model.ScenarioCategory
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TarotKnowledgeBaseTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    private fun assetFile(relativePath: String): File {
        val candidates = listOf(
            File("app/src/main/assets/tarot/$relativePath"),
            File("src/main/assets/tarot/$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Asset file not found: $relativePath (cwd=${File(".").absolutePath})")
    }

    @Test
    fun `all 78 cards in tarot_cards_vi json deserialize with enriched Phase 1 fields`() {
        val deck = json.decodeFromString<TarotDeckDto>(assetFile("tarot_cards_vi.json").readText(Charsets.UTF_8))
        assertEquals(78, deck.cards.size)

        deck.cards.forEach { card ->
            val domain = card.toDomain()
            assertTrue("Missing upright keywords_vi for ${domain.id}", domain.upright.keywordsVi.isNotEmpty())
            assertTrue("Missing reversed keywords_vi for ${domain.id}", domain.reversed.keywordsVi.isNotEmpty())
            assertTrue("Expected 3+ upright variants for ${domain.id}", domain.upright.coreMeaningVariants.size >= 3)
            assertTrue("Expected 3+ reversed variants for ${domain.id}", domain.reversed.coreMeaningVariants.size >= 3)
            assertTrue("Missing upright emotionalState for ${domain.id}", domain.upright.emotionalState.isNotBlank())
            assertTrue("Missing upright strengths for ${domain.id}", domain.upright.strengths.isNotEmpty())
            assertTrue("Missing upright challenges for ${domain.id}", domain.upright.challenges.isNotEmpty())
            assertTrue("Missing doNotApplyWhen for ${domain.id}", domain.upright.doNotApplyWhen.isNotEmpty())
            assertTrue("Missing symbolismList for ${domain.id}", domain.symbolismList.isNotEmpty())
            assertTrue("Missing positionNuances.future for ${domain.id}", domain.positionNuances.future.isNotBlank())
            assertTrue("Missing domains.family for ${domain.id}", domain.domains.family.isNotBlank())
            assertTrue("Missing domains.personalGrowth for ${domain.id}", domain.domains.personalGrowth.isNotBlank())
            assertTrue("Missing reflectionQuestions for ${domain.id}", domain.reflectionQuestions.size >= 2)
        }
    }

    @Test
    fun `spreads, scenarios, combinations, and templates_vi json deserialize cleanly`() {
        val spreads = json.decodeFromString<SpreadsCatalogDto>(assetFile("spreads.json").readText(Charsets.UTF_8))
        assertEquals(4, spreads.spreads.size)
        val futureSlot = spreads.spreads.flatMap { it.slots }.first { it.slotRole == "future" && it.labelEn == "Future" }
        assertFalse(futureSlot.psychologicalRoleVi.contains("chắc chắn", ignoreCase = true))

        val scenarios = json.decodeFromString<ScenariosCatalogDto>(assetFile("scenarios.json").readText(Charsets.UTF_8))
            .scenarios.map { it.toDomain() }
        assertTrue(scenarios.any { it.category == ScenarioCategory.LOVE })
        assertTrue(scenarios.any { it.category == ScenarioCategory.CAREER })
        assertTrue(scenarios.any { it.category == ScenarioCategory.FAMILY })
        assertTrue(scenarios.any { it.category == ScenarioCategory.PERSONAL_GROWTH })
        assertTrue(scenarios.size >= 18)

        val combinations = json.decodeFromString<CombinationsCatalogDto>(assetFile("combinations.json").readText(Charsets.UTF_8))
            .toDomain()
        assertTrue(combinations.elementalRules.isNotEmpty())
        assertTrue(combinations.valenceTrajectoryRules.isNotEmpty())
        assertTrue(combinations.orientationRatioRules.isNotEmpty())
        assertTrue(combinations.archetypalPairings.any { it.cardIds.containsAll(listOf("major_16", "major_17")) })

        val templates = json.decodeFromString<TemplatesCatalogDto>(assetFile("templates_vi.json").readText(Charsets.UTF_8))
        assertEquals(6, templates.sections.size)
        assertTrue(templates.sections.all { it.openingVariantsVi.size >= 3 })
    }
}
