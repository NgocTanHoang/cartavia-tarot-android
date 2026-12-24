package com.cartavia.app.domain.model

enum class EmotionalProbeCategory {
    COLOR_LIGHT,
    FIRST_SYMBOL,
    INNER_RHYTHM
}

enum class EmotionalProbeOption(
    val category: EmotionalProbeCategory,
    val labelVi: String
) {
    // 1. Color & Light Resonance
    MIST_IVORY(EmotionalProbeCategory.COLOR_LIGHT, "Sương sớm tĩnh lặng"),
    DEEP_BORDEAUX(EmotionalProbeCategory.COLOR_LIGHT, "Đỏ rượu trầm ấm"),
    QUIET_OLIVE(EmotionalProbeCategory.COLOR_LIGHT, "Xanh rêu sâu lắng"),
    AMBER_GOLD(EmotionalProbeCategory.COLOR_LIGHT, "Ánh vàng hổ phách"),

    // 2. First-Glance Symbol
    HALF_OPEN_DOOR(EmotionalProbeCategory.FIRST_SYMBOL, "Cánh cửa khép hờ"),
    LANTERN_IN_MIST(EmotionalProbeCategory.FIRST_SYMBOL, "Ngọn đèn giữa sương"),
    HIDDEN_STREAM(EmotionalProbeCategory.FIRST_SYMBOL, "Dòng nước chảy ngầm"),
    WIND_TOWER(EmotionalProbeCategory.FIRST_SYMBOL, "Đỉnh tháp đón gió"),

    // 3. Inner Rhythm
    OBSERVING(EmotionalProbeCategory.INNER_RHYTHM, "Chậm rãi, muốn quan sát"),
    CONTEMPLATING(EmotionalProbeCategory.INNER_RHYTHM, "Lưng chừng, nhiều suy tư"),
    NEEDING_COMFORT(EmotionalProbeCategory.INNER_RHYTHM, "Hơi chùng xuống, cần vỗ về"),
    READY_TO_MOVE(EmotionalProbeCategory.INNER_RHYTHM, "Sẵn sàng bước tiếp")
}

data class EmotionalProbeSet(
    val category: EmotionalProbeCategory,
    val promptVi: String,
    val options: List<EmotionalProbeOption>
)

object EmotionalProbeBank {
    val sets: List<EmotionalProbeSet> = listOf(
        EmotionalProbeSet(
            category = EmotionalProbeCategory.COLOR_LIGHT,
            promptVi = "Sắc thái không gian nào gần với tâm trạng bạn nhất lúc này?",
            options = listOf(
                EmotionalProbeOption.MIST_IVORY,
                EmotionalProbeOption.DEEP_BORDEAUX,
                EmotionalProbeOption.QUIET_OLIVE,
                EmotionalProbeOption.AMBER_GOLD
            )
        ),
        EmotionalProbeSet(
            category = EmotionalProbeCategory.FIRST_SYMBOL,
            promptVi = "Nếu bước vào một bức tranh cổ, ánh nhìn của bạn dừng lại ở đâu đầu tiên?",
            options = listOf(
                EmotionalProbeOption.HALF_OPEN_DOOR,
                EmotionalProbeOption.LANTERN_IN_MIST,
                EmotionalProbeOption.HIDDEN_STREAM,
                EmotionalProbeOption.WIND_TOWER
            )
        ),
        EmotionalProbeSet(
            category = EmotionalProbeCategory.INNER_RHYTHM,
            promptVi = "Nhịp điệu bên trong bạn hôm nay giống điều gì hơn?",
            options = listOf(
                EmotionalProbeOption.OBSERVING,
                EmotionalProbeOption.CONTEMPLATING,
                EmotionalProbeOption.NEEDING_COMFORT,
                EmotionalProbeOption.READY_TO_MOVE
            )
        )
    )

    fun selectForSession(index: Int): EmotionalProbeSet {
        val safeIndex = ((index % sets.size) + sets.size) % sets.size
        return sets[safeIndex]
    }
}
