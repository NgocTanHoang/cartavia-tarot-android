package com.cartavia.app.data.local.v3

import android.content.res.AssetManager
import com.cartavia.app.domain.model.v3.CardSemanticsV3File
import com.cartavia.app.domain.model.v3.CardSymbolismV3File
import com.cartavia.app.domain.model.v3.CardsV3File
import com.cartavia.app.domain.model.v3.ConceptsV3File
import com.cartavia.app.domain.model.v3.ContextualMeaningsV3File
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3Manifest
import com.cartavia.app.domain.model.v3.NarrativeRulesV3File
import com.cartavia.app.domain.model.v3.ReflectionPromptsV3File
import com.cartavia.app.domain.model.v3.RelationshipsV3File
import com.cartavia.app.domain.model.v3.ScenariosV3File
import com.cartavia.app.domain.model.v3.SpreadsV3File
import com.cartavia.app.domain.model.v3.SuggestedActionsV3File
import com.cartavia.app.domain.model.v3.TransitionsV3File
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Loads normalized Knowledge Base V3.0 JSON files from Android AssetManager
 * or from a JVM directory (for deterministic unit testing without Robolectric).
 */
class KnowledgeBaseV3Loader(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        explicitNulls = false
    }
) {
    fun loadFromDirectory(dir: File): KnowledgeBaseV3 {
        require(dir.isDirectory) { "KB V3 directory not found: ${dir.absolutePath}" }
        return loadWithReader { fileName ->
            File(dir, fileName).readText(Charsets.UTF_8)
        }
    }

    fun loadFromAssets(assets: AssetManager, basePath: String = "tarot/v3"): KnowledgeBaseV3 {
        val prefix = basePath.trimEnd('/')
        return loadWithReader { fileName ->
            assets.open("$prefix/$fileName").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    private fun loadWithReader(readText: (String) -> String): KnowledgeBaseV3 {
        val manifest = json.decodeFromString(
            KnowledgeBaseV3Manifest.serializer(),
            readText("manifest.json")
        )
        val cards = json.decodeFromString(CardsV3File.serializer(), readText("cards.json")).cards
        val semantics = json.decodeFromString(
            CardSemanticsV3File.serializer(),
            readText("card_semantics.json")
        ).semantics
        val symbolism = json.decodeFromString(
            CardSymbolismV3File.serializer(),
            readText("card_symbolism.json")
        ).symbolism
        val contextual = json.decodeFromString(
            ContextualMeaningsV3File.serializer(),
            readText("contextual_meanings.json")
        ).contextual_meanings
        val concepts = json.decodeFromString(ConceptsV3File.serializer(), readText("concepts.json")).concepts
        val relationships = json.decodeFromString(
            RelationshipsV3File.serializer(),
            readText("relationships.json")
        ).relationships
        val scenarios = json.decodeFromString(ScenariosV3File.serializer(), readText("scenarios.json")).scenarios
        val spreads = json.decodeFromString(SpreadsV3File.serializer(), readText("spreads.json")).spreads
        val narrativeRules = json.decodeFromString(
            NarrativeRulesV3File.serializer(),
            readText("narrative_rules.json")
        ).rules
        val actions = json.decodeFromString(
            SuggestedActionsV3File.serializer(),
            readText("suggested_actions_vi.json")
        ).actions
        val prompts = json.decodeFromString(
            ReflectionPromptsV3File.serializer(),
            readText("reflection_prompts_vi.json")
        ).prompts
        val transitions = json.decodeFromString(
            TransitionsV3File.serializer(),
            readText("transitions_vi.json")
        ).transitions

        return KnowledgeBaseV3(
            manifest = manifest,
            cards = cards,
            semantics = semantics,
            symbolism = symbolism,
            contextualMeanings = contextual,
            concepts = concepts,
            relationships = relationships,
            scenarios = scenarios,
            spreads = spreads,
            narrativeRules = narrativeRules,
            suggestedActions = actions,
            reflectionPrompts = prompts,
            transitions = transitions
        )
    }
}
