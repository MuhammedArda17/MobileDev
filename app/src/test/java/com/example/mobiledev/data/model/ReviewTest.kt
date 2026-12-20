package com.example.mobiledev.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests voor de gemiddelde score van een winkel (extra feature: beoordelingen). */
class ReviewTest {

    @Test
    fun noReviews_givesCountZero() {
        val rating = calculateRating(emptyList())
        assertEquals(0, rating.count)
        assertEquals(0.0, rating.average, 0.0001)
    }

    @Test
    fun average_isCalculatedOverAllReviews() {
        val rating = calculateRating(listOf(5, 4, 3))
        assertEquals(3, rating.count)
        assertEquals(4.0, rating.average, 0.0001)
    }

    @Test
    fun average_canHaveDecimals() {
        assertEquals(4.5, calculateRating(listOf(5, 4)).average, 0.0001)
    }

    @Test
    fun invalidValues_areIgnored() {
        val rating = calculateRating(listOf(5, 0, 9, -1))
        assertEquals(1, rating.count)
        assertEquals(5.0, rating.average, 0.0001)
    }
}
