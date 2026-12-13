package com.medleaf.journal.ui
import com.medleaf.journal.data.Review
import org.junit.Assert.*
import org.junit.Test

class AtlasTest {
    @Test fun accentAndBatchSearch() {
        val review=Review(strainName="Café",batchNumber="B710",thoughts="earthy")
        assertTrue(review.matchesQuery("cafe B71 earthy", emptyList()))
        assertFalse(review.matchesQuery("cafe B72", emptyList()))
    }
    @Test fun priceGuards() {
        val review=Review(strainName="Test",pricePaid=85.0,packSizeGrams=10.0)
        assertEquals(8.5,review.unitCost()!!,0.0001)
        assertNull(review.copy(packSizeGrams=0.0).unitCost())
        assertNull(review.copy(pricePaid=null).unitCost())
    }
    @Test fun distinguishAliases() {
        assertEquals("Humulene",noteFor("α-Caryophyllene")?.name)
        assertEquals("Caryophyllene",noteFor("β-Caryophyllene")?.name)
        assertNull(noteFor("Caryophyllene oxide"))
        assertEquals(atlas.size,atlas.distinctBy { it.name }.size)
    }
}
