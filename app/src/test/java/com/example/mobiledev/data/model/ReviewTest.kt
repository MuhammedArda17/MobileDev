package com.example.mobiledev.data.model

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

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

    @Test
    fun distribution_countsEveryScore_andAlwaysHasFiveEntries() {
        val distribution = ratingDistribution(listOf(5, 5, 3, 1))
        assertEquals(listOf(5, 4, 3, 2, 1), distribution.keys.toList())
        assertEquals(2, distribution[5])
        assertEquals(0, distribution[4])
        assertEquals(1, distribution[3])
        assertEquals(0, distribution[2])
        assertEquals(1, distribution[1])
    }

    @Test
    fun distribution_ofNoReviews_isAllZero() {
        assertEquals(listOf(0, 0, 0, 0, 0), ratingDistribution(emptyList()).values.toList())
    }

    @Test
    fun newestReviewComesFirst_andReviewsWithoutDateLast() {
        val old = Review(id = "old", rating = 3, createdAt = Timestamp(Date(1_000)))
        val recent = Review(id = "recent", rating = 5, createdAt = Timestamp(Date(9_000)))
        val noDate = Review(id = "none", rating = 4, createdAt = null)

        val sorted = sortNewestFirst(listOf(noDate, old, recent))

        assertEquals(listOf("recent", "old", "none"), sorted.map { it.id })
    }
}
