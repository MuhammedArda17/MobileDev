package com.example.mobiledev.ui.merchant

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests voor het scherm "Beoordelingen" van de handelaar: de sterretjes en de balkjes. */
class MerchantReviewsUiStateTest {

    @Test
    fun toStars_showsFilledAndEmptyStars() {
        assertEquals("★★★★★", 5.toStars())
        assertEquals("★★★☆☆", 3.toStars())
        assertEquals("★☆☆☆☆", 1.toStars())
    }

    @Test
    fun toStars_staysBetweenZeroAndFive() {
        assertEquals("☆☆☆☆☆", 0.toStars())
        assertEquals("★★★★★", 9.toStars())
        assertEquals("☆☆☆☆☆", (-2).toStars())
    }

    @Test
    fun share_withoutReviews_isZero() {
        assertEquals(0f, MerchantReviewsUiState().share(5), 0.0001f)
    }

    @Test
    fun share_isThePartOfAllReviewsWithThatScore() {
        val state = MerchantReviewsUiState(
            count = 4,
            distribution = mapOf(5 to 3, 4 to 0, 3 to 1, 2 to 0, 1 to 0)
        )
        assertEquals(0.75f, state.share(5), 0.0001f)
        assertEquals(0.25f, state.share(3), 0.0001f)
        assertEquals(0f, state.share(4), 0.0001f)
    }

    @Test
    fun share_forAScoreThatIsMissing_isZero() {
        val state = MerchantReviewsUiState(count = 2, distribution = mapOf(5 to 2))
        assertEquals(0f, state.share(1), 0.0001f)
    }
}
