package app.glose.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelStatusTest {
    @Test
    fun fractionIsZeroWhenTotalUnknown() {
        assertEquals(0f, ModelStatus.Downloading(5, 0).fraction, 0f)
    }

    @Test
    fun fractionIsBytesOverTotal() {
        assertEquals(0.25f, ModelStatus.Downloading(25, 100).fraction, 0f)
    }
}
