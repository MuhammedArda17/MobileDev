package com.example.mobiledev.ui.merchant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mobiledev.R

/** Scherm "Beoordelingen": gemiddelde score, verdeling per score en alle opmerkingen van klanten. */
@Composable
fun MerchantReviewsScreen(
    onBack: () -> Unit,
    viewModel: MerchantReviewsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errorRes = state.errorRes

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.reviews_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
        }

        when {
            state.isLoading -> CenteredText { CircularProgressIndicator() }
            errorRes != null -> CenteredText {
                Text(stringResource(errorRes), color = MaterialTheme.colorScheme.error)
            }
            state.count == 0 -> CenteredText {
                Text(stringResource(R.string.reviews_empty), textAlign = TextAlign.Center)
            }
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item { SummaryCard(state) }
                items(state.reviews, key = { it.id }) { review -> ReviewCard(review) }
            }
        }
    }
}

/** Gemiddelde score met per score een balkje (5 sterren bovenaan). */
@Composable
private fun SummaryCard(state: MerchantReviewsUiState) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.reviews_average, state.average),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                stringResource(R.string.reviews_count, state.count),
                style = MaterialTheme.typography.bodyMedium
            )
            for (stars in 5 downTo 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$stars ★", modifier = Modifier.width(40.dp), style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(progress = state.share(stars), modifier = Modifier.weight(1f))
                    Text(
                        "${state.distribution[stars] ?: 0}",
                        modifier = Modifier
                            .width(32.dp)
                            .padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/** Eén beoordeling: sterren, datum en de opmerking van de klant (als die er is). */
@Composable
private fun ReviewCard(review: ReviewItem) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    review.rating.toStars(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(review.dateText, style = MaterialTheme.typography.bodySmall)
            }
            if (review.comment.isNotEmpty()) {
                Text(review.comment, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Zet de inhoud in het midden van het scherm. */
@Composable
private fun CenteredText(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
