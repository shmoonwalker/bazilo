package app.bazilo.ads

import kotlin.test.Test
import kotlin.test.assertEquals

class AdContentRatingTest {
    @Test
    fun requestConfigurationUsesGeneralAudienceCap() {
        assertEquals("G", AdContentRating.MAX)
    }
}
