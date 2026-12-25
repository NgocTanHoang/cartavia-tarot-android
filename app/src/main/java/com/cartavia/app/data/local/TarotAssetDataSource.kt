package com.cartavia.app.data.local

import android.content.Context
import com.cartavia.app.domain.model.CardConceptMappingSpec
import com.cartavia.app.domain.model.CardRelationshipEdgeSpec
import com.cartavia.app.domain.model.CardRelationshipType
import com.cartavia.app.domain.model.ConceptNodeSpec
import com.cartavia.app.domain.model.CuratedActionSpec
import com.cartavia.app.domain.model.CuratedPromptSpec
import com.cartavia.app.domain.model.NarrativeFragmentSpec
import com.cartavia.app.domain.model.TarotKnowledgeBase
import com.cartavia.app.domain.model.TransitionsKnowledgeSpec
import com.cartavia.app.domain.nlp.EmotionKeywordsDatasetDto
import com.cartavia.app.domain.nlp.IntentKeywordsDatasetDto
import com.cartavia.app.domain.nlp.QuestionPatternsDatasetDto
import com.cartavia.app.domain.nlp.VietnameseNlpLexicon
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ConceptNodeDto(
    val id: String,
    @SerialName("label_vi") val labelVi: String,
    val related: List<String> = emptyList()
)

@Serializable
private data class ConceptsCatalogDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    val concepts: List<ConceptNodeDto> = emptyList()
)

@Serializable
private data class CardConceptMappingDto(
    @SerialName("card_id") val cardId: String,
    @SerialName("upright_concepts") val uprightConcepts: List<String> = emptyList(),
    @SerialName("reversed_concepts") val reversedConcepts: List<String> = emptyList(),
    val element: String = ""
)

@Serializable
private data class CardRelationshipEdgeDto(
    @SerialName("source_id") val sourceId: String,
    @SerialName("target_id") val targetId: String,
    val type: String,
    @SerialName("synthesis_vi") val synthesisVi: String
)

@Serializable
private data class CardRelationshipsCatalogDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    @SerialName("card_concepts") val cardConcepts: List<CardConceptMappingDto> = emptyList(),
    val relationships: List<CardRelationshipEdgeDto> = emptyList()
)

@Serializable
private data class NarrativeFragmentDto(
    val id: String,
    @SerialName("applicable_cards") val applicableCards: List<String> = emptyList(),
    val orientation: String? = null,
    val concepts: List<String> = emptyList(),
    val focus: List<String> = emptyList(),
    val intent: List<String> = emptyList(),
    val scenario: List<String> = emptyList(),
    val position: List<String> = emptyList(),
    val tone: String = "CALM_GROUNDED",
    @SerialName("text_vi") val textVi: String,
    val version: String = "1.0.0",
    @SerialName("review_status") val reviewStatus: String = "APPROVED"
)

@Serializable
private data class NarrativeFragmentsCatalogDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    val fragments: List<NarrativeFragmentDto> = emptyList()
)

@Serializable
private data class TransitionsCatalogDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    @SerialName("slot_connectors_vi") val slotConnectorsVi: List<String> = emptyList(),
    @SerialName("contrast_connectors_vi") val contrastConnectorsVi: List<String> = emptyList(),
    @SerialName("reinforce_connectors_vi") val reinforceConnectorsVi: List<String> = emptyList(),
    @SerialName("synthesis_openings_vi") val synthesisOpeningsVi: List<String> = emptyList()
)

@Serializable
private data class CuratedPromptDto(
    val id: String,
    val concepts: List<String> = emptyList(),
    val focus: List<String> = emptyList(),
    val scenarios: List<String> = emptyList(),
    val intents: List<String> = emptyList(),
    @SerialName("applicable_cards") val applicableCards: List<String> = emptyList(),
    @SerialName("text_vi") val textVi: String,
    val version: String = "1.0.0",
    @SerialName("review_status") val reviewStatus: String = "APPROVED"
)

@Serializable
private data class ReflectionPromptsCatalogDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    val prompts: List<CuratedPromptDto> = emptyList()
)

@Serializable
private data class CuratedActionDto(
    val id: String,
    val concepts: List<String> = emptyList(),
    val focus: List<String> = emptyList(),
    val scenarios: List<String> = emptyList(),
    val intents: List<String> = emptyList(),
    @SerialName("applicable_cards") val applicableCards: List<String> = emptyList(),
    @SerialName("text_vi") val textVi: String,
    val version: String = "1.0.0",
    @SerialName("review_status") val reviewStatus: String = "APPROVED"
)

@Serializable
private data class SuggestedActionsCatalogDto(
    @SerialName("schema_version") val schemaVersion: String = "1.0.0",
    val actions: List<CuratedActionDto> = emptyList()
)

@Singleton
class TarotAssetDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    suspend fun loadDeck(): TarotDeckDto = withContext(Dispatchers.IO) {
        json.decodeFromString<TarotDeckDto>(readAssetText(ASSET_CARDS_PATH))
    }

    suspend fun loadKnowledgeBase(): TarotKnowledgeBase = withContext(Dispatchers.IO) {
        val spreads = json.decodeFromString<SpreadsCatalogDto>(readAssetText(ASSET_SPREADS_PATH))
            .spreads.map { it.toDomain() }
        val scenarios = json.decodeFromString<ScenariosCatalogDto>(readAssetText(ASSET_SCENARIOS_PATH))
            .scenarios.map { it.toDomain() }
        val combinations = json.decodeFromString<CombinationsCatalogDto>(readAssetText(ASSET_COMBINATIONS_PATH))
            .toDomain()
        val templates = json.decodeFromString<TemplatesCatalogDto>(readAssetText(ASSET_TEMPLATES_PATH))
            .sections.map { it.toDomain() }

        val concepts = decodeOptional<ConceptsCatalogDto>(ASSET_CONCEPTS_PATH)?.concepts
            ?.map { ConceptNodeSpec(it.id, it.labelVi, it.related) }
            .orEmpty()

        val relCatalog = decodeOptional<CardRelationshipsCatalogDto>(ASSET_RELATIONSHIPS_PATH)
        val cardMappings = relCatalog?.cardConcepts
            ?.map { CardConceptMappingSpec(it.cardId, it.uprightConcepts, it.reversedConcepts, it.element) }
            .orEmpty()
        val relationships = relCatalog?.relationships?.mapNotNull { dto ->
            val type = CardRelationshipType.entries.firstOrNull { it.name == dto.type.uppercase() }
                ?: return@mapNotNull null
            CardRelationshipEdgeSpec(dto.sourceId, dto.targetId, type, dto.synthesisVi)
        }.orEmpty()

        val fragments = decodeOptional<NarrativeFragmentsCatalogDto>(ASSET_FRAGMENTS_PATH)?.fragments
            ?.map {
                NarrativeFragmentSpec(
                    id = it.id,
                    applicableCards = it.applicableCards,
                    orientation = it.orientation,
                    concepts = it.concepts,
                    focus = it.focus,
                    intent = it.intent,
                    scenario = it.scenario,
                    position = it.position,
                    tone = it.tone,
                    textVi = it.textVi,
                    version = it.version,
                    reviewStatus = it.reviewStatus
                )
            }.orEmpty()

        val transitionsDto = decodeOptional<TransitionsCatalogDto>(ASSET_TRANSITIONS_PATH)
        val transitions = TransitionsKnowledgeSpec(
            slotConnectorsVi = transitionsDto?.slotConnectorsVi.orEmpty(),
            contrastConnectorsVi = transitionsDto?.contrastConnectorsVi.orEmpty(),
            reinforceConnectorsVi = transitionsDto?.reinforceConnectorsVi.orEmpty(),
            synthesisOpeningsVi = transitionsDto?.synthesisOpeningsVi.orEmpty()
        )

        val curatedPrompts = decodeOptional<ReflectionPromptsCatalogDto>(ASSET_PROMPTS_PATH)?.prompts
            ?.map {
                CuratedPromptSpec(
                    id = it.id,
                    concepts = it.concepts,
                    focus = it.focus,
                    scenarios = it.scenarios,
                    intents = it.intents,
                    applicableCards = it.applicableCards,
                    textVi = it.textVi,
                    version = it.version,
                    reviewStatus = it.reviewStatus
                )
            }
            .orEmpty()

        val curatedActions = decodeOptional<SuggestedActionsCatalogDto>(ASSET_ACTIONS_PATH)?.actions
            ?.map {
                CuratedActionSpec(
                    id = it.id,
                    concepts = it.concepts,
                    focus = it.focus,
                    scenarios = it.scenarios,
                    intents = it.intents,
                    applicableCards = it.applicableCards,
                    textVi = it.textVi,
                    version = it.version,
                    reviewStatus = it.reviewStatus
                )
            }
            .orEmpty()

        val nlpLexicon = VietnameseNlpLexicon(
            intentDataset = decodeOptional<IntentKeywordsDatasetDto>(ASSET_INTENT_KEYWORDS_PATH)
                ?: IntentKeywordsDatasetDto(),
            emotionDataset = decodeOptional<EmotionKeywordsDatasetDto>(ASSET_EMOTION_KEYWORDS_PATH)
                ?: EmotionKeywordsDatasetDto(),
            questionDataset = decodeOptional<QuestionPatternsDatasetDto>(ASSET_QUESTION_PATTERNS_PATH)
                ?: QuestionPatternsDatasetDto()
        )

        TarotKnowledgeBase(
            spreads = spreads,
            scenarios = scenarios,
            combinations = combinations,
            templates = templates,
            concepts = concepts,
            cardConceptMappings = cardMappings,
            cardRelationships = relationships,
            narrativeFragments = fragments,
            transitions = transitions,
            curatedPrompts = curatedPrompts,
            curatedActions = curatedActions,
            nlpLexicon = nlpLexicon
        )
    }

    private inline fun <reified T> decodeOptional(path: String): T? = runCatching {
        json.decodeFromString<T>(readAssetText(path))
    }.getOrNull()

    private fun readAssetText(path: String): String =
        context.assets.open(path)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

    private companion object {
        const val ASSET_CARDS_PATH = "tarot/tarot_cards_vi.json"
        const val ASSET_SPREADS_PATH = "tarot/spreads.json"
        const val ASSET_SCENARIOS_PATH = "tarot/scenarios.json"
        const val ASSET_COMBINATIONS_PATH = "tarot/combinations.json"
        const val ASSET_TEMPLATES_PATH = "tarot/templates_vi.json"
        const val ASSET_CONCEPTS_PATH = "tarot/concepts.json"
        const val ASSET_RELATIONSHIPS_PATH = "tarot/card_relationships.json"
        const val ASSET_FRAGMENTS_PATH = "tarot/narrative_fragments_vi.json"
        const val ASSET_TRANSITIONS_PATH = "tarot/transitions_vi.json"
        const val ASSET_PROMPTS_PATH = "tarot/reflection_prompts_vi.json"
        const val ASSET_ACTIONS_PATH = "tarot/suggested_actions_vi.json"
        const val ASSET_INTENT_KEYWORDS_PATH = "tarot/intent_keywords_vi.json"
        const val ASSET_EMOTION_KEYWORDS_PATH = "tarot/emotion_keywords_vi.json"
        const val ASSET_QUESTION_PATTERNS_PATH = "tarot/question_patterns_vi.json"
    }
}
