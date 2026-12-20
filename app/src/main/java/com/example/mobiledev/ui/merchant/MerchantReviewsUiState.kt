package com.example.mobiledev.ui.merchant

import androidx.annotation.StringRes

/** Eén beoordeling in de lijst, klaar om te tonen. */
data class ReviewItem(
    val id: String,
    val rating: Int,        // 1 tot 5
    val comment: String,    // kan leeg zijn
    val dateText: String    // "20/12/2026"
)

/** Alles wat het scherm "Beoordelingen" van de handelaar toont. */
data class MerchantReviewsUiState(
    val isLoading: Boolean = true,
    val average: Double = 0.0,
    val count: Int = 0,
    val distribution: Map<Int, Int> = emptyMap(),   // sterren -> aantal, van 5 tot 1
    val reviews: List<ReviewItem> = emptyList(),    // nieuwste eerst
    @StringRes val errorRes: Int? = null
) {
    /** Aandeel (0 tot 1) van de beoordelingen met deze score, voor de balkjes. */
    fun share(stars: Int): Float =
        if (count == 0) 0f else (distribution[stars] ?: 0).toFloat() / count
}

/** 4 -> "★★★★☆" */
fun Int.toStars(): String = "★".repeat(coerceIn(0, 5)) + "☆".repeat(5 - coerceIn(0, 5))
