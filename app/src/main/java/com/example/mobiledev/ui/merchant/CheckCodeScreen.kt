package com.example.mobiledev.ui.merchant

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mobiledev.R
import com.example.mobiledev.data.model.ReservationStatus

/** H6: ophaalcode van de klant controleren en als opgehaald markeren. */
@Composable
fun CheckCodeScreen(
    onBack: () -> Unit,
    viewModel: CheckCodeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.check_code_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.check_code_hint), style = MaterialTheme.typography.bodyMedium)

        OutlinedTextField(
            value = state.code,
            onValueChange = viewModel::onCodeChange,
            label = { Text(stringResource(R.string.field_pickup_code)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = viewModel::search,
            enabled = !state.isSearching,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isSearching) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.action_check_code))
            }
        }

        state.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }

        // Gevonden reservatie
        state.found?.let { reservation ->
            val status = ReservationStatus.fromValue(reservation.status)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(reservation.bagTitle, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.order_quantity, reservation.quantity))
                    Text(
                        stringResource(
                            when (status) {
                                ReservationStatus.RESERVED -> R.string.status_reserved
                                ReservationStatus.COLLECTED -> R.string.status_collected
                                ReservationStatus.CANCELLED -> R.string.status_cancelled
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (status == ReservationStatus.RESERVED) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                    if (status == ReservationStatus.RESERVED) {
                        Button(
                            onClick = viewModel::markCollected,
                            enabled = !state.isMarking,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.isMarking) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.action_mark_collected))
                            }
                        }
                    }
                }
            }
        }

        state.infoRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.primary) }

        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
    }
}
