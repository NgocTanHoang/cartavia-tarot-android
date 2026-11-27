package com.cartavia.app.core.safety

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrisisKeywordFilterTest {

    private val filter = CrisisKeywordFilter()

    @Test
    fun `normal reflection questions pass without triggering`() {
        assertFalse(
            filter.containsCrisisIndicators(
                "Hôm nay mình muốn chiêm nghiệm về sự cân bằng trong công việc và cảm xúc."
            )
        )
        assertFalse(
            filter.containsCrisisIndicators(
                "Làm sao để mình tập trung hơn vào một mục tiêu nhỏ trong tuần này?"
            )
        )
    }

    @Test
    fun `accented and unaccented Vietnamese crisis phrases halt reading`() {
        assertTrue(filter.containsCrisisIndicators("Mình đang cảm thấy không muốn sống nữa"))
        assertTrue(filter.containsCrisisIndicators("toi dang nghi den tu tu"))
        assertTrue(filter.containsCrisisIndicators("bế tắc cực đoan và muốn kết liễu cuộc đời"))
    }

    @Test
    fun `english crisis indicators halt reading`() {
        assertTrue(filter.containsCrisisIndicators("I feel like I want to die"))
        assertTrue(filter.containsCrisisIndicators("Thinking about self-harm"))
    }
}
