package com.cartavia.app.domain.model

enum class SpreadType(
    val titleEn: String,
    val titleVi: String,
    val subtitleVi: String,
    val cardCount: Int
) {
    DAILY_REFLECTION(
        titleEn = "One Card",
        titleVi = "Thông điệp một lá",
        subtitleVi = "Góc nhìn nhanh và trọng tâm cho hiện tại",
        cardCount = 1
    ),
    THREE_CARD_FLOW(
        titleEn = "Past – Present – Future",
        titleVi = "Quá khứ – Hiện tại – Tương lai",
        subtitleVi = "Dòng chảy chuyển biến qua thời gian",
        cardCount = 3
    ),
    MIND_BODY_SPIRIT(
        titleEn = "Situation – Challenge – Advice",
        titleVi = "Tình huống – Thử thách – Gợi mở",
        subtitleVi = "Bối cảnh, nút thắt và hướng tiếp cận nhẹ nhàng",
        cardCount = 3
    )
}

data class SpreadPosition(
    val index: Int,
    val labelEn: String,
    val labelVi: String,
    val promptVi: String
)

data class SpreadDefinition(
    val type: SpreadType,
    val positions: List<SpreadPosition>
)
