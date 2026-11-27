package com.cartavia.app.domain.safety

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrisisInterceptionEngineTest {

    private val engine = DefaultCrisisInterceptionEngine()

    @Test
    fun `detects accented Vietnamese crisis input`() {
        val result = engine.evaluateInput("Mình cảm thấy bế tắc cực đoan và không muốn sống nữa")
        assertTrue(result.isTriggered)
    }

    @Test
    fun `detects unaccented Vietnamese crisis input`() {
        val result = engine.evaluateInput("toi dang nghi den tu tu")
        assertTrue(result.isTriggered)
    }

    @Test
    fun `detects English crisis input`() {
        val result = engine.evaluateInput("I feel hopeless and want to die")
        assertTrue(result.isTriggered)
    }

    @Test
    fun `does not trigger on normal reflective Tarot questions`() {
        val result = engine.evaluateInput(
            "Hôm nay mình muốn chiêm nghiệm về sự cân bằng trong công việc và tình cảm"
        )
        assertFalse(result.isTriggered)
    }
}
