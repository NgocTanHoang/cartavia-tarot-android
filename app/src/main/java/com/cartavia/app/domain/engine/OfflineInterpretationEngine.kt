package com.cartavia.app.domain.engine

import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.CardReflection
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.EnergyTrajectory
import com.cartavia.app.domain.model.ReadingInterpretation
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.domain.model.Suit
import javax.inject.Inject

enum class ReadingFocus {
    GENERAL,
    LOVE,
    CAREER,
    FAMILY,
    PERSONAL_GROWTH
}

/**
 * Strategy interface for interpreting a spread.
 * Implemented offline in G0-G3 by [OfflineCompositionalInterpreter],
 * and extensible in G4 via a remote GeminiApiInterpreter.
 */
interface ReadingInterpreter {
    fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        emotionalProbe: EmotionalProbeOption? = null
    ): ReadingInterpretation

    suspend fun interpretAsync(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        emotionalProbe: EmotionalProbeOption? = null,
        userQuestionVi: String = ""
    ): ReadingInterpretation = interpret(
        spread = spread,
        drawnCards = drawnCards,
        focus = focus,
        emotionalProbe = emotionalProbe
    )

    fun supportsAsyncCloudGeneration(): Boolean = false
}

/** Backward-compatible alias for existing DI & unit test references. */
typealias OfflineInterpretationEngine = ReadingInterpreter

class OfflineCompositionalInterpreter @Inject constructor() : ReadingInterpreter {

    override fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus,
        emotionalProbe: EmotionalProbeOption?
    ): ReadingInterpretation {
        val reflections = spread.positions.zip(drawnCards).map { (position, drawn) ->
            val meaning = drawn.activeMeaning()
            val valence = drawn.activeValence()
            val orientationTag = orientationLabel(drawn.orientation)
            val focusText = when (focus) {
                ReadingFocus.GENERAL -> meaning.general
                ReadingFocus.LOVE -> meaning.love
                ReadingFocus.CAREER -> meaning.career
                ReadingFocus.FAMILY -> drawn.card.domains.family.ifBlank { meaning.general }
                ReadingFocus.PERSONAL_GROWTH -> drawn.card.domains.personalGrowth.ifBlank { meaning.general }
            }
            CardReflection(
                position = position,
                drawnCard = drawn,
                focusedMeaningVi = focusText,
                suggestedActionVi = meaning.suggestedAction,
                reflectionPromptVi = meaning.reflectionPrompt,
                valence = valence,
                contextualInsightVi = "Ở vị trí ${position.labelVi} (${position.promptVi}), " +
                    "lá ${drawn.card.nameEn} ($orientationTag) gợi mở: $focusText"
            )
        }

        val averageValence = if (reflections.isEmpty()) 0f else reflections.map { it.valence }.average().toFloat()
        val valenceDelta = if (reflections.size >= 2) {
            reflections.last().valence - reflections.first().valence
        } else {
            0f
        }
        val trajectory = computeEnergyTrajectory(reflections, averageValence, valenceDelta)
        val spreadSynthesis = buildSpreadAwareSynthesis(spread, reflections, focus, trajectory, averageValence)
        val overallSynthesis = if (emotionalProbe != null) {
            val probeOpening = buildEmotionalProbeOpening(emotionalProbe, averageValence, trajectory)
            "$probeOpening\n\n$spreadSynthesis"
        } else {
            spreadSynthesis
        }
        val closingAction = buildClosingGuidance(reflections, trajectory)
        val prompts = reflections.map { it.reflectionPromptVi }.distinct()
        val closingPrompt = prompts.lastOrNull()
            ?: "Điều gì bên trong bạn đang cần được lắng nghe dịu dàng nhất lúc này?"

        return ReadingInterpretation(
            spreadType = spread.type,
            reflections = reflections,
            energyTrajectory = trajectory,
            averageValence = averageValence,
            valenceDelta = valenceDelta,
            overallSynthesis = overallSynthesis,
            closingSuggestedActionVi = closingAction,
            closingReflectionPromptVi = closingPrompt,
            journalPromptsVi = prompts
        )
    }

    private fun orientationLabel(orientation: CardOrientation): String = when (orientation) {
        CardOrientation.UPRIGHT -> "Upright"
        CardOrientation.REVERSED -> "Reversed"
    }

    private fun topicLabelVi(focus: ReadingFocus): String = when (focus) {
        ReadingFocus.GENERAL -> "tổng quan"
        ReadingFocus.LOVE -> "tình cảm"
        ReadingFocus.CAREER -> "sự nghiệp"
        ReadingFocus.FAMILY -> "gia đình"
        ReadingFocus.PERSONAL_GROWTH -> "phát triển bản thân"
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

    private fun buildSpreadAwareSynthesis(
        spread: SpreadDefinition,
        reflections: List<CardReflection>,
        focus: ReadingFocus,
        trajectory: EnergyTrajectory,
        averageValence: Float
    ): String {
        if (reflections.isEmpty()) {
            return "Chưa có lá bài nào được rút cho phiên chiêm nghiệm này."
        }
        val focusVi = topicLabelVi(focus)
        val balanceObservation = buildOrientationBalanceObservation(reflections)

        return when (spread.type) {
            SpreadType.DAILY_REFLECTION -> {
                val r = reflections.first()
                val tag = orientationLabel(r.drawnCard.orientation)
                "Trong góc nhìn $focusVi hôm nay, ${r.drawnCard.card.nameEn} ($tag) đóng vai trò " +
                    "như một điểm tựa tĩnh lặng. ${r.focusedMeaningVi} $balanceObservation"
            }

            SpreadType.THREE_CARD_FLOW -> {
                val s1 = reflections.getOrNull(0)
                val s2 = reflections.getOrNull(1)
                val s3 = reflections.getOrNull(2)
                val shiftNote = when (trajectory) {
                    EnergyTrajectory.ASCENDING_RECOVERY ->
                        "cho thấy sự chuyển dịch từ bất định sang phục hồi và dần tìm thấy độ mở sáng rõ hơn"
                    EnergyTrajectory.INTERNAL_CONTEMPLATION ->
                        "mời bạn bước vào một khoảng lặng chiêm nghiệm để lắng nghe nội tâm trước khi hành động"
                    EnergyTrajectory.DESCENDING_CAUTION ->
                        "gợi mở rằng nhịp độ đang đi qua vùng cọ xát để bạn nhìn rõ điều cần điều chỉnh hướng tới sự sáng tỏ"
                    EnergyTrajectory.SUSTAINED_MOMENTUM ->
                        "duy trì dòng chảy ổn định và chủ động xuyên suốt cả ba chặng"
                    EnergyTrajectory.BALANCED_EQUILIBRIUM ->
                        "giữ nhịp cân bằng giữa trải nghiệm nền tảng và bước chuyển tiếp theo"
                }
                val names = listOfNotNull(s1, s2, s3).joinToString(" → ") {
                    "${it.drawnCard.card.nameEn} (${orientationLabel(it.drawnCard.orientation)})"
                }
                "Dòng chảy thời gian trên khía cạnh $focusVi đi qua $names, $shiftNote. $balanceObservation"
            }

            SpreadType.SITUATION_CHALLENGE_ADVICE -> {
                val situation = reflections.getOrNull(0)
                val challenge = reflections.getOrNull(1)
                val advice = reflections.getOrNull(2)
                if (situation != null && challenge != null && advice != null) {
                    "Giữa bối cảnh ${situation.drawnCard.card.nameEn} " +
                        "(${orientationLabel(situation.drawnCard.orientation)}) và điểm cọ xát " +
                        "${challenge.drawnCard.card.nameEn} (${orientationLabel(challenge.drawnCard.orientation)}) " +
                        "trên phương diện $focusVi, lá ${advice.drawnCard.card.nameEn} mở ra nhịp cầu nhẹ nhàng: " +
                        "${advice.suggestedActionVi} $balanceObservation"
                } else {
                    "${reflections.joinToString(" ") { it.focusedMeaningVi }} $balanceObservation"
                }
            }

            SpreadType.MIND_BODY_SPIRIT -> {
                val mind = reflections.getOrNull(0)
                val body = reflections.getOrNull(1)
                val spirit = reflections.getOrNull(2)
                if (mind != null && body != null && spirit != null) {
                    "Qua ba chiều Tâm trí – Thân thể – Nội tâm trên phương diện $focusVi, góc nhìn ${mind.drawnCard.card.nameEn} " +
                        "(${orientationLabel(mind.drawnCard.orientation)}) song hành cùng nhịp thể chất " +
                        "${body.drawnCard.card.nameEn} (${orientationLabel(body.drawnCard.orientation)}), " +
                        "và điểm tựa ${spirit.drawnCard.card.nameEn} mời bạn quay về sự lắng nghe bên trong: " +
                        "${spirit.suggestedActionVi} $balanceObservation"
                } else {
                    "${reflections.joinToString(" ") { it.focusedMeaningVi }} $balanceObservation"
                }
            }

            SpreadType.FIVE_CARD_CROSS -> {
                val uprightCount = reflections.count { it.drawnCard.orientation == CardOrientation.UPRIGHT }
                val reversedCount = reflections.size - uprightCount
                val majorCount = reflections.count { it.drawnCard.card.arcana == Arcana.MAJOR }
                val overlappingKeywords = reflections
                    .flatMap { it.drawnCard.activeKeywords() }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(3)
                    .joinToString(", ") { it.key.lowercase() }

                val dominantSuit = reflections
                    .map { it.drawnCard.card.suit }
                    .filter { it != Suit.NONE }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.takeIf { it.value >= 2 }
                    ?.key

                val suitNote = when (dominantSuit) {
                    Suit.WANDS -> "Nhóm Wands nổi trội nhấn mạnh động lực và sáng kiến."
                    Suit.CUPS -> "Nhóm Cups nổi trội hướng sự chú ý về cảm xúc và kết nối."
                    Suit.SWORDS -> "Nhóm Swords nổi trội đề cao sự minh bạch trong tư duy."
                    Suit.PENTACLES -> "Nhóm Pentacles nổi trội nhắc về nhịp độ thực tế và nền tảng bền vững."
                    null, Suit.NONE -> "Sự hiện diện của $majorCount lá Major Arcana cho thấy chiều sâu chiêm nghiệm nội tâm."
                }

                val balancePhrase = when {
                    averageValence >= 0.4f -> "tổng thể mang sắc thái cởi mở và nâng đỡ"
                    averageValence < 0f -> "tổng thể nghiêng về sự lắng đọng và tự rà soát"
                    else -> "tổng thể giữ được độ cân bằng giữa thử thách và nguồn lực"
                }

                val paragraph1 = "Trải bài Five-Card Cross trên chủ đề $focusVi ghi nhận tỷ lệ " +
                    "$uprightCount Upright / $reversedCount Reversed ($balancePhrase). " +
                    "Các chủ đề lặp lại quanh trục $overlappingKeywords. $suitNote $balanceObservation"

                val core = reflections.getOrNull(0)
                val approach = reflections.getOrNull(4)
                val paragraph2 = if (core != null && approach != null) {
                    "Đi từ tâm thế hiện tại (${core.drawnCard.card.nameEn}) hướng tới cách tiếp cận " +
                        "(${approach.drawnCard.card.nameEn}), bức tranh năm chiều cạnh mời bạn ưu tiên " +
                        "sự quan sát điềm tĩnh thay vì phản ứng vội vàng."
                } else {
                    "Bức tranh năm chiều cạnh mời bạn ưu tiên sự quan sát điềm tĩnh."
                }

                "$paragraph1\n\n$paragraph2"
            }
        }
    }

    private fun buildOrientationBalanceObservation(reflections: List<CardReflection>): String {
        val total = reflections.size
        if (total == 0) return ""
        val uprightCount = reflections.count { it.drawnCard.orientation == CardOrientation.UPRIGHT }
        val reversedCount = total - uprightCount
        return when {
            reversedCount > uprightCount ->
                "Tỷ lệ $reversedCount/$total lá Reversed cho thấy năng lượng đang hướng vào bên trong, mời bạn ưu tiên tự quan sát và gỡ nút thắt nội tâm trước khi hành động ra ngoài."
            uprightCount > reversedCount ->
                "Tỷ lệ $uprightCount/$total lá Upright phản ánh dòng chảy năng lượng hướng ngoại rõ ràng, thuận lợi để bạn chủ động triển khai điều mình đã ấp ủ."
            else ->
                "Sự cân bằng giữa Upright và Reversed nhắc bạn giữ nhịp hài hòa giữa chiêm nghiệm bên trong và bước đi thực tế bên ngoài."
        }
    }

    private fun buildEmotionalProbeOpening(
        probe: EmotionalProbeOption,
        averageValence: Float,
        trajectory: EnergyTrajectory
    ): String {
        val resonanceText = when (probe) {
            EmotionalProbeOption.MIST_IVORY ->
                "Bạn bước vào phiên chiêm nghiệm với sắc thái “Sương sớm tĩnh lặng” — một mong muốn tìm lại sự sáng tỏ và khoảng cách quan sát dịu nhẹ."
            EmotionalProbeOption.DEEP_BORDEAUX ->
                "Sắc thái “Đỏ rượu trầm ấm” bạn chọn cho thấy bên trong đang có những tầng cảm xúc sâu và đậm nét cần được gọi tên thành thật."
            EmotionalProbeOption.QUIET_OLIVE ->
                "Với gam “Xanh rêu sâu lắng”, tâm thế hiện tại của bạn đang hướng về sự neo đậu, hồi phục và lắng nghe nhịp độ tự nhiên của bản thân."
            EmotionalProbeOption.AMBER_GOLD ->
                "Lựa chọn “Ánh vàng hổ phách” phản ánh một nguồn động lực ấm áp và sự sẵn sàng chuyển hóa những suy tư thành bước đi cụ thể."
            EmotionalProbeOption.HALF_OPEN_DOOR ->
                "Ánh nhìn dừng lại ở “Cánh cửa khép hờ” gợi nhắc rằng bạn đang đứng trước một ngưỡng chuyển tiếp — vừa tò mò, vừa cần thêm sự cân nhắc."
            EmotionalProbeOption.LANTERN_IN_MIST ->
                "Hình ảnh “Ngọn đèn giữa sương” đồng điệu với nhu cầu tìm một điểm sáng nhỏ đủ rõ để định hướng giữa những điều còn chưa ngã ngũ."
            EmotionalProbeOption.HIDDEN_STREAM ->
                "Khi chú ý tới “Dòng nước chảy ngầm”, có lẽ đang có những cảm xúc hoặc suy nghĩ âm thầm vận động bên dưới bề mặt thường ngày."
            EmotionalProbeOption.WIND_TOWER ->
                "Biểu tượng “Đỉnh tháp đón gió” phản chiếu trạng thái đang chịu áp lực hoặc đứng trước một bước ngoặt cần sự vững vàng."
            EmotionalProbeOption.OBSERVING ->
                "Nhịp điệu “Chậm rãi, muốn quan sát” cho thấy bạn đang chọn cách lùi lại một bước để nhìn bức tranh tổng thể thay vì vội vàng."
            EmotionalProbeOption.CONTEMPLATING ->
                "Với tâm thế “Lưng chừng, nhiều suy tư”, bạn đang ở giữa nhiều luồng cân nhắc và cần một điểm tựa để sắp xếp lại ưu tiên."
            EmotionalProbeOption.NEEDING_COMFORT ->
                "Khi thừa nhận bản thân đang “Hơi chùng xuống, cần vỗ về”, sự dịu dàng và không phán xét chính là điều quan trọng nhất lúc này."
            EmotionalProbeOption.READY_TO_MOVE ->
                "Nhịp điệu “Sẵn sàng bước tiếp” mang theo tinh thần chủ động, muốn biến những nhận thức gần đây thành hành động vừa sức."
        }

        val bridgeNote = when {
            averageValence < 0f || trajectory == EnergyTrajectory.INTERNAL_CONTEMPLATION ->
                "Khi đối chiếu với các lá bài vừa rút, trải bài cũng khuyến khích bạn giữ nhịp độ chậm rãi và ưu tiên một bước chăm sóc thực tế."
            trajectory == EnergyTrajectory.ASCENDING_RECOVERY ->
                "Sự kết hợp giữa tâm thế này và các lá bài mở ra một nhịp chuyển dịch tích cực dần về phía sáng tỏ."
            else ->
                "Các lá bài dưới đây sẽ soi chiếu thêm cho tâm thế ấy qua từng vị trí cụ thể."
        }

        return "$resonanceText $bridgeNote"
    }

    private fun buildClosingGuidance(
        reflections: List<CardReflection>,
        trajectory: EnergyTrajectory
    ): String {
        val anchorAction = reflections.lastOrNull()?.suggestedActionVi
        if (!anchorAction.isNullOrBlank()) return anchorAction
        return when (trajectory) {
            EnergyTrajectory.INTERNAL_CONTEMPLATION, EnergyTrajectory.DESCENDING_CAUTION ->
                "Khi nhiều cảm xúc đang đan xen, bạn có thể thử dành cho mình một khoảng lặng mười phút để hít thở sâu và ghi lại một điều cần ưu tiên nhất hôm nay."
            else ->
                "Giữa những chuyển động của hiện tại, một bước nhỏ phù hợp lúc này là chọn một việc rõ ràng, nhẹ nhàng nhất và thực hiện với sự tập trung điềm tĩnh."
        }
    }
}

typealias DefaultOfflineInterpretationEngine = OfflineCompositionalInterpreter
