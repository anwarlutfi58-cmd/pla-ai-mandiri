package id.pla.aimandiri

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelAiTest {
    @Test
    fun tokenisasiSamaDenganPelatihan() {
        assertEquals(
            listOf("tolong", "putarkan", "musik", "dong"),
            ModelAi.tokenisasi("Tolong putarkan musik dong!")
        )
        assertEquals(listOf("jam", "berapa"), ModelAi.tokenisasi("Jam berapa?"))
        assertEquals(emptyList<String>(), ModelAi.tokenisasi("?!..."))
    }
}
