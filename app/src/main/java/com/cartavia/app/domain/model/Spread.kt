package com.cartavia.app.domain.model

enum class DeckScope(val labelVi: String) {
    MAJOR_ARCANA_ONLY("Bộ Ẩn Chính (22 lá)"),
    FULL_DECK("Toàn bộ (78 lá)")
}

enum class SpreadType(
    val titleEn: String,
    val titleVi: String,
    val subtitleVi: String,
    val cardCount: Int
) {
    DAILY_REFLECTION(
        titleEn = "One Card",
        titleVi = "Thông điệp một lá",
        subtitleVi = "Góc nhìn trọng tâm và điểm tựa cho hiện tại",
        cardCount = 1
    ),
    THREE_CARD_FLOW(
        titleEn = "Past – Present – Future",
        titleVi = "Quá khứ – Hiện tại – Tương lai",
        subtitleVi = "Dòng chảy chuyển biến qua thời gian",
        cardCount = 3
    ),
    SITUATION_CHALLENGE_ADVICE(
        titleEn = "Situation – Challenge – Advice",
        titleVi = "Tình huống – Thử thách – Gợi mở",
        subtitleVi = "Bối cảnh, nút thắt và hướng tiếp cận nhẹ nhàng",
        cardCount = 3
    ),
    MIND_BODY_SPIRIT(
        titleEn = "Mind – Body – Spirit",
        titleVi = "Tâm trí – Thân thể – Nội tâm",
        subtitleVi = "Suy nghĩ, trải nghiệm thể chất và giá trị bên trong",
        cardCount = 3
    ),
    FIVE_CARD_CROSS(
        titleEn = "Five-Card Cross",
        titleVi = "Chữ thập năm lá",
        subtitleVi = "Phân tích toàn diện năm chiều cạnh nội tâm",
        cardCount = 5
    )
}

data class SpreadPosition(
    val index: Int,
    val labelEn: String,
    val labelVi: String,
    val promptVi: String,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.5f
)

data class SpreadDefinition(
    val type: SpreadType,
    val positions: List<SpreadPosition>
)
