package com.cartavia.app.domain.engine.v3

import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.v3.CardRelationshipV3
import com.cartavia.app.domain.model.v3.EvidenceCertainty
import com.cartavia.app.domain.model.v3.EvidenceType
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import com.cartavia.app.domain.model.v3.NarrativeEvidence
import com.cartavia.app.domain.nlp.VietnameseNlpAnalysis
import javax.inject.Inject
import javax.inject.Singleton

data class ExtractedUserContext(
    val userFacts: List<String>,
    val userConcerns: List<String>,
    val unsupportedAssumptionsToAvoid: List<String>,
    val detectedEvidenceTags: Set<String>,
    val hasQuestionForm: Boolean,
    val hasThirdPartyConcern: Boolean,
    val hasHypothetical: Boolean,
    val hasDoubleNegation: Boolean,
    val uncertaintyLevel: String // "EXPLICIT_FACT", "CONDITIONAL", "UNKNOWN"
)

/**
 * Conservative Evidence Builder for Knowledge Base V3.0.
 * Strictly separates:
 *  - Explicit user-stated facts (clauses stated declaratively, never questions or fears)
 *  - User questions / fears / hypotheticals / third-party concerns
 *  - Symbolic card meanings & relationships (marked SYMBOLIC / CONDITIONAL)
 *  - Optional examples (gated by evidenceRequirements)
 */
@Singleton
class EvidenceBuilder @Inject constructor() {

    fun extractUserContext(
        rawQuestion: String,
        nlp: VietnameseNlpAnalysis = VietnameseNlpAnalysis.empty(rawQuestion)
    ): ExtractedUserContext {
        val cleaned = rawQuestion.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) {
            return ExtractedUserContext(
                userFacts = emptyList(),
                userConcerns = emptyList(),
                unsupportedAssumptionsToAvoid = DEFAULT_UNSUPPORTED_WARNINGS,
                detectedEvidenceTags = emptySet(),
                hasQuestionForm = false,
                hasThirdPartyConcern = false,
                hasHypothetical = false,
                hasDoubleNegation = false,
                uncertaintyLevel = "UNKNOWN"
            )
        }

        val sentences = cleaned.split(Regex("(?<=[.?!;])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val facts = mutableListOf<String>()
        val concerns = mutableListOf<String>()
        val avoidList = mutableListOf<String>()
        var anyQuestion = false
        var anyThirdParty = false
        var anyHypothetical = false
        var anyDoubleNeg = false

        for (sent in sentences) {
            val lower = sent.lowercase()
            if (DOUBLE_NEGATION_RE.containsMatchIn(lower)) {
                anyDoubleNeg = true
            }
            val isThirdParty = THIRD_PARTY_RE.containsMatchIn(lower)
            if (isThirdParty) anyThirdParty = true
            val isHypothetical = HYPOTHETICAL_RE.containsMatchIn(lower)
            if (isHypothetical) anyHypothetical = true
            val isQuestion = sent.endsWith("?") || QUESTION_CUE_RE.containsMatchIn(lower)

            if (isQuestion) {
                anyQuestion = true
                concerns += sent
                if (lower.contains("phản bội") || lower.contains("lừa dối")) {
                    avoidList += "Không suy diễn người khác đang phản bội hoặc lừa dối như một sự thật."
                }
                if (lower.contains("sai ngành") || lower.contains("sai nghề")) {
                    avoidList += "Không kết luận người dùng đã chọn sai ngành/nghề."
                }
            } else if (isHypothetical || isThirdParty) {
                // Never turn hypotheticals or unverified third-party claims into user facts
                concerns += sent
            } else {
                // Split declarative sentence into concise clauses; exclude uncertain "không chắc / sợ rằng" clauses
                val clauses = sent.split(Regex("\\s*,\\s*|\\s+nhưng\\s+"))
                    .map { it.trim().trimEnd('.') }
                    .filter { it.length >= 4 }
                for (cl in clauses) {
                    val clLower = cl.lowercase()
                    if (UNCERTAIN_CLAUSE_RE.containsMatchIn(clLower) || FEAR_HOPE_RE.containsMatchIn(clLower)) {
                        concerns += cl
                    } else if (clLower.startsWith("mình ") || clLower.startsWith("tôi ") ||
                        clLower.startsWith("em ") || FACT_VERB_RE.containsMatchIn(clLower)
                    ) {
                        facts += cl
                    } else {
                        // Conservative fallback: keep in concerns rather than elevating ambiguous text to fact
                        concerns += cl
                    }
                }
            }
        }

        val tags = detectEvidenceTags(cleaned.lowercase())
        if (tags.contains("JOB_APPLICATION")) {
            avoidList += "Không khẳng định nhà tuyển dụng đã từ chối hoặc người dùng thiếu năng lực."
        }
        val uncertainty = when {
            facts.isNotEmpty() && !anyQuestion && !anyHypothetical -> "EXPLICIT_FACT"
            facts.isNotEmpty() || concerns.isNotEmpty() -> "CONDITIONAL"
            else -> "UNKNOWN"
        }

        return ExtractedUserContext(
            userFacts = facts.distinct(),
            userConcerns = concerns.distinct(),
            unsupportedAssumptionsToAvoid = (avoidList + DEFAULT_UNSUPPORTED_WARNINGS).distinct(),
            detectedEvidenceTags = tags,
            hasQuestionForm = anyQuestion,
            hasThirdPartyConcern = anyThirdParty,
            hasHypothetical = anyHypothetical,
            hasDoubleNegation = anyDoubleNeg,
            uncertaintyLevel = uncertainty
        )
    }

    fun buildEvidenceList(
        rawQuestion: String,
        focus: ReadingFocus,
        scenarioLabelVi: String?,
        emotionalProbe: EmotionalProbeOption?,
        drawnCards: List<DrawnCard>,
        relationships: List<CardRelationshipV3>,
        kb: KnowledgeBaseV3,
        nlp: VietnameseNlpAnalysis = VietnameseNlpAnalysis.empty(rawQuestion)
    ): List<NarrativeEvidence> {
        val out = mutableListOf<NarrativeEvidence>()
        val extracted = extractUserContext(rawQuestion, nlp)

        extracted.userFacts.forEachIndexed { idx, fact ->
            out += NarrativeEvidence(
                evidenceId = "ev_fact_$idx",
                evidenceType = EvidenceType.USER_STATED_FACT,
                source = "user_question",
                content = fact,
                certainty = EvidenceCertainty.EXPLICIT,
                allowedUsage = listOf("DIRECT_REFERENCE", "GROUNDING"),
                forbiddenUsage = listOf("EXTRAPOLATE_UNSTATED_EVENTS")
            )
        }

        if (focus != ReadingFocus.GENERAL || !scenarioLabelVi.isNullOrBlank()) {
            out += NarrativeEvidence(
                evidenceId = "ev_ctx_focus",
                evidenceType = EvidenceType.USER_SELECTED_CONTEXT,
                source = "user_selection",
                content = buildString {
                    append(focus.name)
                    if (!scenarioLabelVi.isNullOrBlank()) append(" / $scenarioLabelVi")
                },
                certainty = EvidenceCertainty.EXPLICIT,
                allowedUsage = listOf("DOMAIN_FRAMING")
            )
        }

        if (emotionalProbe != null) {
            out += NarrativeEvidence(
                evidenceId = "ev_emotion_probe",
                evidenceType = EvidenceType.USER_REPORTED_EMOTION,
                source = "emotional_probe",
                content = emotionalProbe.labelVi,
                certainty = EvidenceCertainty.HIGH,
                allowedUsage = listOf("TONE_ADJUSTMENT", "EMPATHETIC_ACKNOWLEDGMENT"),
                forbiddenUsage = listOf("CLINICAL_DIAGNOSIS")
            )
        }

        drawnCards.forEach { drawn ->
            val ori = if (drawn.orientation == CardOrientation.REVERSED) "REVERSED" else "UPRIGHT"
            val sem = kb.semanticsFor(drawn.card.id, ori)
            if (sem != null) {
                out += NarrativeEvidence(
                    evidenceId = "ev_core_${drawn.card.id}_$ori",
                    evidenceType = EvidenceType.CARD_CORE_MEANING,
                    source = "kb_v3_semantics",
                    content = sem.coreMeaning,
                    sourceCardId = drawn.card.id,
                    orientation = ori,
                    certainty = EvidenceCertainty.SYMBOLIC,
                    allowedUsage = listOf("INTERPRETATION", "SYNTHESIS"),
                    forbiddenUsage = sem.forbiddenInferences
                )
            }
            val ctx = kb.contextualMeaningFor(drawn.card.id, ori, focus.name)
            if (ctx != null) {
                out += NarrativeEvidence(
                    evidenceId = "ev_ctx_${drawn.card.id}_${ori}_${focus.name}",
                    evidenceType = EvidenceType.CONTEXTUAL_INTERPRETATION,
                    source = "kb_v3_contextual",
                    content = ctx.meaning,
                    sourceCardId = drawn.card.id,
                    orientation = ori,
                    certainty = EvidenceCertainty.CONDITIONAL,
                    supportedBy = listOf("ev_core_${drawn.card.id}_$ori"),
                    allowedUsage = listOf("SLOT_MEANING", "SYNTHESIS")
                )
                // Only attach optional examples when ALL evidenceRequirements are satisfied
                val reqsMet = ctx.evidenceRequirements.all { it in extracted.detectedEvidenceTags }
                if (reqsMet && ctx.optionalExamples.isNotEmpty()) {
                    ctx.optionalExamples.forEachIndexed { exIdx, ex ->
                        out += NarrativeEvidence(
                            evidenceId = "ev_ex_${drawn.card.id}_${ori}_${focus.name}_$exIdx",
                            evidenceType = EvidenceType.OPTIONAL_EXAMPLE,
                            source = "kb_v3_optional_example",
                            content = ex,
                            sourceCardId = drawn.card.id,
                            orientation = ori,
                            certainty = EvidenceCertainty.CONDITIONAL,
                            supportedBy = ctx.evidenceRequirements,
                            allowedUsage = listOf("ILLUSTRATIVE_ONLY"),
                            forbiddenUsage = listOf("CLAIM_AS_USER_FACT")
                        )
                    }
                }
            }
            kb.symbolismFor(drawn.card.id).take(1).forEach { sym ->
                out += NarrativeEvidence(
                    evidenceId = "ev_sym_${sym.symbolId}",
                    evidenceType = EvidenceType.CARD_SYMBOLISM,
                    source = sym.artworkVersion,
                    content = sym.symbolicMeaning,
                    sourceCardId = drawn.card.id,
                    orientation = ori,
                    certainty = EvidenceCertainty.SYMBOLIC,
                    allowedUsage = listOf("METAPHOR", "VISUAL_LINK"),
                    forbiddenUsage = listOf("LITERAL_PREDICTION")
                )
            }
        }

        relationships.forEach { rel ->
            out += NarrativeEvidence(
                evidenceId = "ev_rel_${rel.relationshipId}",
                evidenceType = EvidenceType.CARD_RELATIONSHIP,
                source = "kb_v3_relationships",
                content = rel.synthesisHint,
                sourceCardId = rel.sourceCardId,
                certainty = EvidenceCertainty.CONDITIONAL,
                supportedBy = listOf(rel.sourceCardId, rel.targetCardId),
                allowedUsage = listOf("MULTI_CARD_LINK", "SYNTHESIS")
            )
        }

        return out
    }

    private fun detectEvidenceTags(lowerQuestion: String): Set<String> = buildSet {
        if (lowerQuestion.contains("tin nhắn") || lowerQuestion.contains("nhắn tin") ||
            lowerQuestion.contains("inbox") || lowerQuestion.contains("chat")
        ) add("TEXT_COMMUNICATION")
        if (lowerQuestion.contains("cv") || lowerQuestion.contains("hồ sơ") ||
            lowerQuestion.contains("phỏng vấn") || lowerQuestion.contains("ứng tuyển")
        ) add("JOB_APPLICATION")
    }

    companion object {
        private val QUESTION_CUE_RE = Regex(
            "(?:có phải|liệu|có nên|tại sao|vì sao|khi nào|làm sao|như thế nào|bao giờ|hay không)",
            RegexOption.IGNORE_CASE
        )
        private val THIRD_PARTY_RE = Regex(
            "(?:người ấy|anh ấy|cô ấy|đối phương|họ có|bạn trai|bạn gái|sếp có|nhà tuyển dụng có)",
            RegexOption.IGNORE_CASE
        )
        private val HYPOTHETICAL_RE = Regex(
            "^(?:nếu|giả sử|lỡ|trường hợp)\\b",
            RegexOption.IGNORE_CASE
        )
        private val DOUBLE_NEGATION_RE = Regex(
            "(?:không thể không|chẳng phải không|không phải là không|chưa hẳn là không)",
            RegexOption.IGNORE_CASE
        )
        private val UNCERTAIN_CLAUSE_RE = Regex(
            "(?:chưa chắc|không chắc|có vẻ|hình như|dường như|có lẽ|không biết)",
            RegexOption.IGNORE_CASE
        )
        private val FEAR_HOPE_RE = Regex(
            "(?:mình sợ|em sợ|tôi sợ|lo rằng|mong rằng|hy vọng rằng)",
            RegexOption.IGNORE_CASE
        )
        private val FACT_VERB_RE = Regex(
            "(?:vừa tốt nghiệp|đã gửi|đã nộp|chưa được gọi|đã nghỉ|đang làm|đang học|đã chia tay|vừa chia tay)",
            RegexOption.IGNORE_CASE
        )
        private val DEFAULT_UNSUPPORTED_WARNINGS = listOf(
            "Không biến câu hỏi hoặc nỗi lo thành sự kiện chắc chắn.",
            "Không khẳng định suy nghĩ hoặc ý định riêng của người thứ ba."
        )
    }
}
