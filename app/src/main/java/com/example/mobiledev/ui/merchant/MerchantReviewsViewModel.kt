package com.example.mobiledev.ui.merchant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.R
import com.example.mobiledev.data.model.Review
import com.example.mobiledev.data.model.calculateRating
import com.example.mobiledev.data.model.ratingDistribution
import com.example.mobiledev.data.model.sortNewestFirst
import com.example.mobiledev.data.repository.ReviewRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * ViewModel voor "Beoordelingen" van de handelaar (extra feature).
 * Het winkel-id is de uid van de handelaar, dus we luisteren naar de beoordelingen met die storeId.
 */
class MerchantReviewsViewModel(
    private val repo: ReviewRepository = ReviewRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _state = MutableStateFlow(MerchantReviewsUiState())
    val state: StateFlow<MerchantReviewsUiState> = _state.asStateFlow()

    init {
        observeReviews()
    }

    /** Volgt de beoordelingen van de eigen winkel realtime en berekent gemiddelde, verdeling en lijst. */
    private fun observeReviews() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _state.update { it.copy(isLoading = false, errorRes = R.string.error_not_logged_in) }
            return
        }
        viewModelScope.launch {
            repo.observeStoreReviews(uid)
                .catch { _state.update { it.copy(isLoading = false, errorRes = R.string.error_load_reviews) } }
                .collect { reviews ->
                    val sorted = sortNewestFirst(reviews)
                    val ratings = sorted.map { it.rating }
                    val summary = calculateRating(ratings)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorRes = null,
                            average = summary.average,
                            count = summary.count,
                            distribution = ratingDistribution(ratings),
                            reviews = sorted.map { review -> review.toItem() }
                        )
                    }
                }
        }
    }

    /** Zet een beoordeling om naar een item voor het scherm, met de datum als tekst. */
    private fun Review.toItem(): ReviewItem = ReviewItem(
        id = id,
        rating = rating,
        comment = comment.trim(),
        dateText = createdAt?.toDate()
            ?.let { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(it) }
            ?: ""
    )
}
