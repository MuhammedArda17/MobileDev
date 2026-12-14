package com.example.mobiledev.ui.customer

import com.example.mobiledev.data.model.Bag
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Extra feature: zoekbalk in "Ontdekken". */
class SearchFilterTest {

    private val bag = Bag(
        title = "Verrassingspakket brood",
        storeName = "Bakkerij Centrum",
        description = "Croissants en pistolets van vandaag"
    )

    @Test
    fun emptyQuery_matchesEverything() {
        assertTrue(bag.matchesSearch(""))
        assertTrue(bag.matchesSearch("   "))
    }

    @Test
    fun searchesTitleStoreAndDescription_ignoringCase() {
        assertTrue(bag.matchesSearch("BROOD"))
        assertTrue(bag.matchesSearch("centrum"))
        assertTrue(bag.matchesSearch("croissant"))
    }

    @Test
    fun allWordsMustMatch() {
        assertTrue(bag.matchesSearch("brood centrum"))
        assertFalse(bag.matchesSearch("brood sushi"))
    }
}
