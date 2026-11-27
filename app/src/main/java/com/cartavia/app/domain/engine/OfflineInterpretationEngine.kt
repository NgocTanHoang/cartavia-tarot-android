package com.cartavia.app.domain.engine

import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardReflection
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EnergyTrajectory
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.Suit
import javax.inject.Inject

enum class ReadingFocus {
    GENERAL,
    LOVE,
    CAREER
}

interface OfflineInterpretationEngine {
    fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL
    ): ReadingInterpretation
}

class DefaultOfflineInterpretationEngine @Inject constructor() : OfflineInterpretationEngine {

    override fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus
    ): ReadingInterpretation {
        val reflections = spread.positions.zip(drawnCards).map { (position, drawn) ->
            val meaning = drawn.activeMeaning()
            val valence = drawn.activeValence()
            val orientationLabel = when (drawn.orientation) {
                CardOrientation.UPRIGHT -> "Xuôi"
                CardOrientation.REVERSED -> "Ngược"
            }
            val focusText = when (focus) {
                ReadingFocus.GENERAL -> meaning.general
                ReadingFocus.LOVE -> meaning.love
                ReadingFocus.CAREER -> meaning.career
            }
            CardReflection(
                position = position,
                drawnCard = drawn,
                focusedMeaningVi = focusText,
                suggestedActionVi = meaning.suggestedAction,
                reflectionPromptVi = meaning.reflectionPrompt,
                valence = valence,
                contextualInsightVi = "Ở vị trí ${position.labelEn} (${position.promptVi}), " +
                    "lá ${drawn.card.nameVi} ($orientationLabel) gợi mở: $focusText " +
                    "Gợi ý bước nhỏ: ${meaning.suggestedAction}"
            )
        }

        val averageValence = if (reflections.isEmpty()) {
            0f
        } else {
            reflections.map { it.valence }.average().toFloat()
        }
        val valenceDelta = if (reflections.size >= 2) {
            reflections.last().valence - reflections.first().valence
        } else {
            0f
        }
        val trajectory = computeEnergyTrajectory(reflections, averageValence, valenceDelta)
        val synthesisVi = buildSynergySynthesis(spread, drawnCards, trajectory)
        val prompts = reflections.map { it.reflectionPromptVi }.distinct()

        return ReadingInterpretation(
            spreadType = spread.type,
            reflections = reflections,
            energyTrajectory = trajectory,
            averageValence = averageValence,
            valenceDelta = valenceDelta,
            synthesisVi = synthesisVi,
            journalPromptsVi = prompts
        )
    }

    private fun computeEnergyTrajectory(
        reflections: List<CardReflection>,
        averageValence: Float,
        valenceDelta: Float
    ): EnergyTrajectory {
        if (reflections.isEmpty()) return EnergyTrajectory.BALANCED_EQUILIBRIUM
        if (reflections.size == 1) {
            return when {
                averageValence >= 0.5f -> EnergyTrajectory.SUSTAINED_MOMENTUM
                averageValence < 0f -> EnergyTrajectory.INTERNAL_CONTEMPLATION
                else -> EnergyTrajectory.BALANCED_EQUILIBRIUM
            }
        }

        val firstValence = reflections.first().valence
        val lastValence = reflections.last().valence
        return when {
            firstValence < 0f && lastValence >= 0.5f -> EnergyTrajectory.ASCENDING_RECOVERY
            valenceDelta >= 0.4f -> EnergyTrajectory.ASCENDING_RECOVERY
            averageValence >= 0.5f && valenceDelta > -0.3f -> EnergyTrajectory.SUSTAINED_MOMENTUM
            valenceDelta <= -0.4f -> EnergyTrajectory.DESCENDING_CAUTION
            averageValence < 0f -> EnergyTrajectory.INTERNAL_CONTEMPLATION
            else -> EnergyTrajectory.BALANCED_EQUILIBRIUM
        }
    }

    private fun buildSynergySynthesis(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        trajectory: EnergyTrajectory
    ): String {
        if (drawnCards.isEmpty()) {
            return "Chưa có lá bài nào được rút cho phiên chiêm nghiệm này."
        }

        val cardNames = drawnCards.joinToString(", ") {
            "${it.card.nameVi} (${it.card.romanNumeral})"
        }

        val trajectoryNote = when (trajectory) {
            EnergyTrajectory.ASCENDING_RECOVERY ->
                "Đường cong năng lượng cho thấy sự chuyển dịch từ bất định sang phục hồi, mở ra khoảng thở sáng rõ hơn ở chặng sau."
            EnergyTrajectory.SUSTAINED_MOMENTUM ->
                "Dòng chảy năng lượng duy trì sự cởi mở và chủ động xuyên suốt phiên trải bài."
            EnergyTrajectory.DESCENDING_CAUTION ->
                "Nhịp năng lượng có xu hướng chậm lại về cuối, mời bạn rà soát những điểm nghẽn trước khi bước tiếp."
            EnergyTrajectory.INTERNAL_CONTEMPLATION ->
                "Phần lớn tín hiệu hướng vào nội tâm, phù hợp cho việc lắng nghe và sắp xếp lại suy nghĩ bên trong."
            EnergyTrajectory.BALANCED_EQUILIBRIUM ->
                "Nhịp năng lượng cân bằng, phù hợp để quan sát thực tế và bước đi từng bước vững vàng."
        }

        val majorCount = drawnCards.count { it.card.arcana == Arcana.MAJOR }
        val majorNote = if (majorCount == drawnCards.size && drawnCards.size > 1) {
            " Toàn bộ đều là Ẩn Chính (Major Arcana), phản ánh một chủ đề chiêm nghiệm có chiều sâu."
        } else {
            ""
        }

        val dominantSuit = drawnCards
            .map { it.card.suit }
            .filter { it != Suit.NONE }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.takeIf { it.value >= 2 }
            ?.key

        val suitNote = when (dominantSuit) {
            Suit.WANDS -> " Nhóm Gậy nổi trội nhấn mạnh động lực và sáng kiến."
            Suit.CUPS -> " Nhóm Chén nổi trội hướng sự chú ý về cảm xúc và kết nối."
            Suit.SWORDS -> " Nhóm Kiếm nổi trội đề cao sự minh bạch trong tư duy."
            Suit.PENTACLES -> " Nhóm Tiền nổi trội nhắc về nhịp độ thực tế và nền tảng bền vững."
            null, Suit.NONE -> ""
        }

        return "Phiên ${spread.type.titleEn} kết nối qua $cardNames. $trajectoryNote$majorNote$suitNote"
    }
}
