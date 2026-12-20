package com.example.mobiledev.ui.customer

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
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
import com.example.mobiledev.data.model.ReservationStatus

/** Tabblad "Bestellingen" (K10 + K11): actieve en vroegere reservaties, ook offline. */
@Composable
fun OrdersScreen(viewModel: OrdersViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // K11: eerst bevestigen
    if (state.confirmCancelId != null) {
        AlertDialog(
            onDismissRequest = viewModel::onCancelDismiss,
            title = { Text(stringResource(R.string.cancel_order_title)) },
            text = { Text(stringResource(R.string.cancel_order_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::onCancelConfirm) { Text(stringResource(R.string.action_cancel_order)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCancelDismiss) { Text(stringResource(R.string.action_keep_order)) }
            }
        )
    }

    // Extra feature: beoordeel de winkel met 1 tot 5 sterren
    if (state.reviewOrderId != null) {
        AlertDialog(
            onDismissRequest = viewModel::onReviewDismiss,
            title = { Text(stringResource(R.string.review_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row {
                        for (star in 1..5) {
                            Text(
                                if (star <= state.reviewRating) "★" else "☆",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { viewModel.onReviewRatingChange(star) }
                                    .padding(4.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = state.reviewComment,
                        onValueChange = viewModel::onReviewCommentChange,
                        placeholder = { Text(stringResource(R.string.review_comment_hint)) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::onReviewSubmit,
                    enabled = state.reviewRating in 1..5 && !state.isSubmittingReview
                ) { Text(stringResource(R.string.action_send_review)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onReviewDismiss) { Text(stringResource(R.string.action_close)) }
            }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            stringResource(R.string.orders_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        if (state.isOffline) {
            Text(
                stringResource(R.string.orders_offline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        state.messageRes?.let {
            Text(stringResource(it), style = MaterialTheme.typography.bodyMedium)
        }

        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.active.isEmpty() && state.past.isEmpty() -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.orders_empty), textAlign = TextAlign.Center)
            }
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (state.active.isNotEmpty()) {
                    item { SectionTitle(R.string.orders_active) }
                    items(state.active, key = { it.id }) { order ->
                        OrderCard(
                            order = order,
                            isCancelling = state.cancellingId == order.id,
                            onCancel = { viewModel.onCancelClick(order.id) },
                            onReview = { viewModel.onReviewClick(order.id) }
                        )
                    }
                }
                if (state.past.isNotEmpty()) {
                    item { SectionTitle(R.string.orders_past) }
                    items(state.past, key = { it.id }) { order ->
                        OrderCard(order = order, isCancelling = false, onCancel = {}, onReview = { viewModel.onReviewClick(order.id) })
                    }
                }
            }
        }
    }
}

/** Titel boven een groep bestellingen. */
@Composable
private fun SectionTitle(@StringRes textRes: Int) {
    Text(stringResource(textRes), style = MaterialTheme.typography.titleMedium)
}

/** Eén bestelling: winkel, pakket, ophaaluur, status, ophaalcode (K9) en knoppen om te annuleren of te beoordelen. */
@Composable
private fun OrderCard(order: OrderItem, isCancelling: Boolean, onCancel: () -> Unit, onReview: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(order.storeName, style = MaterialTheme.typography.labelMedium)
                    Text(order.bagTitle, style = MaterialTheme.typography.titleMedium)
                }
                StatusChip(order.status, isExpired = !order.isActive && order.status == ReservationStatus.RESERVED)
            }
            Text(
                stringResource(R.string.order_pickup, order.pickupDay, order.pickupStart, order.pickupEnd),
                style = MaterialTheme.typography.bodySmall
            )
            Text(stringResource(R.string.order_quantity, order.quantity), style = MaterialTheme.typography.bodySmall)

            // K9: ophaalcode tonen zolang de bestelling actief is
            if (order.isActive) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.order_code_label), style = MaterialTheme.typography.labelMedium)
                PickupCode(order.pickupCode)
            }

            // Extra feature: beoordelen nadat het pakket opgehaald is
            if (order.canReview) {
                TextButton(onClick = onReview) { Text(stringResource(R.string.action_review)) }
            }
            if (order.isReviewed) {
                Text(stringResource(R.string.review_done), style = MaterialTheme.typography.bodySmall)
            }

            if (order.canCancel) {
                TextButton(onClick = onCancel, enabled = !isCancelling) {
                    if (isCancelling) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.action_cancel_order), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

/** Klein label met de status: gereserveerd, opgehaald, geannuleerd of verlopen. */
@Composable
private fun StatusChip(status: ReservationStatus, isExpired: Boolean) {
    val textRes = when (status) {
        ReservationStatus.RESERVED -> if (isExpired) R.string.status_expired else R.string.status_reserved
        ReservationStatus.COLLECTED -> R.string.status_collected
        ReservationStatus.CANCELLED -> R.string.status_cancelled
    }
    AssistChip(onClick = {}, label = { Text(stringResource(textRes)) })
}
