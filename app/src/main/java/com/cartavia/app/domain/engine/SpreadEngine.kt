package com.cartavia.app.domain.engine

import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadPosition
import com.cartavia.app.domain.model.SpreadType
import javax.inject.Inject

interface SpreadEngine {
    fun getSpread(type: SpreadType): SpreadDefinition
    fun getAllSpreads(): List<SpreadDefinition>
}

class DefaultSpreadEngine @Inject constructor() : SpreadEngine {

    private val definitions: Map<SpreadType, SpreadDefinition> = mapOf(
        SpreadType.DAILY_REFLECTION to SpreadDefinition(
            type = SpreadType.DAILY_REFLECTION,
            positions = listOf(
                SpreadPosition(
                    index = 0,
                    labelEn = "Focal Insight",
                    labelVi = "Thông điệp trọng tâm",
                    promptVi = "Góc nhìn trọng tâm và điểm tựa cảm xúc cho hôm nay",
                    normalizedX = 0.50f,
                    normalizedY = 0.50f
                )
            )
        ),
        SpreadType.THREE_CARD_FLOW to SpreadDefinition(
            type = SpreadType.THREE_CARD_FLOW,
            positions = listOf(
                SpreadPosition(
                    index = 0,
                    labelEn = "Past",
                    labelVi = "Quá khứ",
                    promptVi = "Bối cảnh hoặc trải nghiệm nền tảng dẫn đến hiện tại",
                    normalizedX = 0.20f,
                    normalizedY = 0.50f
                ),
                SpreadPosition(
                    index = 1,
                    labelEn = "Present",
                    labelVi = "Hiện tại",
                    promptVi = "Trạng thái nhận thức và cảm xúc bạn đang đứng lúc này",
                    normalizedX = 0.50f,
                    normalizedY = 0.50f
                ),
                SpreadPosition(
                    index = 2,
                    labelEn = "Future",
                    labelVi = "Tương lai",
                    promptVi = "Xu hướng chuyển biến và gợi mở cho chặng tiếp theo",
                    normalizedX = 0.80f,
                    normalizedY = 0.50f
                )
            )
        ),
        SpreadType.SITUATION_CHALLENGE_ADVICE to SpreadDefinition(
            type = SpreadType.SITUATION_CHALLENGE_ADVICE,
            positions = listOf(
                SpreadPosition(
                    index = 0,
                    labelEn = "Situation",
                    labelVi = "Tình huống",
                    promptVi = "Bức tranh tổng thể và bối cảnh hiện tại của bạn",
                    normalizedX = 0.20f,
                    normalizedY = 0.55f
                ),
                SpreadPosition(
                    index = 1,
                    labelEn = "Challenge",
                    labelVi = "Thử thách",
                    promptVi = "Nút thắt hoặc điểm cần quan sát kỹ hơn bên trong",
                    normalizedX = 0.50f,
                    normalizedY = 0.42f
                ),
                SpreadPosition(
                    index = 2,
                    labelEn = "Advice",
                    labelVi = "Gợi mở",
                    promptVi = "Hướng tiếp cận nhẹ nhàng và bước nhỏ phù hợp lúc này",
                    normalizedX = 0.80f,
                    normalizedY = 0.55f
                )
            )
        ),
        SpreadType.MIND_BODY_SPIRIT to SpreadDefinition(
            type = SpreadType.MIND_BODY_SPIRIT,
            positions = listOf(
                SpreadPosition(
                    index = 0,
                    labelEn = "Mind",
                    labelVi = "Tâm trí",
                    promptVi = "Dòng suy nghĩ, góc nhìn nhận thức và điều bạn đang bận tâm",
                    normalizedX = 0.20f,
                    normalizedY = 0.55f
                ),
                SpreadPosition(
                    index = 1,
                    labelEn = "Body",
                    labelVi = "Thân thể",
                    promptVi = "Trạng thái năng lượng, nhịp sinh hoạt và cảm nhận thể chất",
                    normalizedX = 0.50f,
                    normalizedY = 0.42f
                ),
                SpreadPosition(
                    index = 2,
                    labelEn = "Spirit",
                    labelVi = "Nội tâm",
                    promptVi = "Giá trị cốt lõi và điểm tựa tinh thần sâu bên trong bạn",
                    normalizedX = 0.80f,
                    normalizedY = 0.55f
                )
            )
        ),
        SpreadType.FIVE_CARD_CROSS to SpreadDefinition(
            type = SpreadType.FIVE_CARD_CROSS,
            positions = listOf(
                SpreadPosition(
                    index = 0,
                    labelEn = "Present Mindset",
                    labelVi = "Tâm thế hiện tại",
                    promptVi = "Trạng thái tinh thần trung tâm bạn đang mang lúc này",
                    normalizedX = 0.50f,
                    normalizedY = 0.50f
                ),
                SpreadPosition(
                    index = 1,
                    labelEn = "Influencing Factor",
                    labelVi = "Yếu tố tác động",
                    promptVi = "Tác động bên ngoài hoặc mối liên hệ đang ảnh hưởng trực tiếp",
                    normalizedX = 0.20f,
                    normalizedY = 0.50f
                ),
                SpreadPosition(
                    index = 2,
                    labelEn = "Core Foundation",
                    labelVi = "Nền tảng cốt lõi",
                    promptVi = "Giá trị, trải nghiệm hoặc gốc rễ sâu bên dưới vấn đề",
                    normalizedX = 0.50f,
                    normalizedY = 0.82f
                ),
                SpreadPosition(
                    index = 3,
                    labelEn = "Mindful Awareness",
                    labelVi = "Điểm cần lưu tâm",
                    promptVi = "Khía cạnh dễ bị bỏ qua cần được quan sát điềm tĩnh",
                    normalizedX = 0.50f,
                    normalizedY = 0.18f
                ),
                SpreadPosition(
                    index = 4,
                    labelEn = "Approach Forward",
                    labelVi = "Hướng tiếp cận",
                    promptVi = "Bước chuyển nhẹ nhàng giúp cân bằng toàn bộ bức tranh",
                    normalizedX = 0.80f,
                    normalizedY = 0.50f
                )
            )
        )
    )

    override fun getSpread(type: SpreadType): SpreadDefinition =
        definitions.getValue(type)

    override fun getAllSpreads(): List<SpreadDefinition> =
        SpreadType.entries.map { getSpread(it) }
}
