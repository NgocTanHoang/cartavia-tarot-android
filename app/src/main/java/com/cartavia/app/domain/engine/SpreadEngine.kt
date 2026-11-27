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
                    labelEn = "Present Anchor",
                    labelVi = "Hiện tại",
                    promptVi = "Góc nhìn trọng tâm và điểm tựa cảm xúc cho hôm nay"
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
                    promptVi = "Bối cảnh hoặc trải nghiệm nền tảng dẫn đến hiện tại"
                ),
                SpreadPosition(
                    index = 1,
                    labelEn = "Present",
                    labelVi = "Hiện tại",
                    promptVi = "Trạng thái nhận thức và cảm xúc bạn đang đứng lúc này"
                ),
                SpreadPosition(
                    index = 2,
                    labelEn = "Future",
                    labelVi = "Tương lai",
                    promptVi = "Xu hướng chuyển biến và gợi mở cho chặng tiếp theo"
                )
            )
        ),
        SpreadType.MIND_BODY_SPIRIT to SpreadDefinition(
            type = SpreadType.MIND_BODY_SPIRIT,
            positions = listOf(
                SpreadPosition(
                    index = 0,
                    labelEn = "Situation",
                    labelVi = "Tình huống",
                    promptVi = "Bức tranh tổng thể và bối cảnh hiện tại của bạn"
                ),
                SpreadPosition(
                    index = 1,
                    labelEn = "Challenge",
                    labelVi = "Thử thách",
                    promptVi = "Nút thắt hoặc điểm cần quan sát kỹ hơn bên trong"
                ),
                SpreadPosition(
                    index = 2,
                    labelEn = "Gentle Guidance",
                    labelVi = "Gợi mở",
                    promptVi = "Hướng tiếp cận nhẹ nhàng và bước nhỏ phù hợp lúc này"
                )
            )
        )
    )

    override fun getSpread(type: SpreadType): SpreadDefinition =
        definitions.getValue(type)

    override fun getAllSpreads(): List<SpreadDefinition> =
        SpreadType.entries.map { getSpread(it) }
}
