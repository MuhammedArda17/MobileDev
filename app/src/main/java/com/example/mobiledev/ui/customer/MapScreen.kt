package com.example.mobiledev.ui.customer

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mobiledev.R
import com.example.mobiledev.ui.map.MapMarker
import com.example.mobiledev.ui.map.OsmMap

/** Tabblad "Kaart" (K4): eigen locatie + een marker per winkel met beschikbare pakketten. */
@Composable
fun MapScreen(
    onOpenBag: (String) -> Unit,
    viewModel: MapViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Enkel opnieuw omzetten als de winkels veranderen (niet bij elke recompositie)
    val markers = remember(state.stores) {
        state.stores.map { MapMarker(it.storeId, it.location, it.storeName) }
    }

    Box(Modifier.fillMaxSize()) {
        OsmMap(
            center = state.center,
            pin = null,
            zoom = 14.0,
            markers = markers,
            myLocation = state.myLocation,
            radiusMeters = state.myLocation?.let { state.radiusKm * 1000.0 },
            onMarkerClick = viewModel::onMarkerClick,
            modifier = Modifier.fillMaxSize()
        )

        // Bovenaan: laden, fout of uitleg
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val errorRes = state.errorRes
            when {
                state.isLoading -> CircularProgressIndicator()
                errorRes != null -> InfoCard(stringResource(errorRes), isError = true)
                state.totalStores == 0 -> InfoCard(stringResource(R.string.map_no_stores))
                state.stores.isEmpty() -> InfoCard(stringResource(R.string.map_none_in_radius, state.radiusKm))
            }
            if (state.myLocation == null) {
                InfoCard(stringResource(R.string.map_no_location))
            }
        }

        // Slider voor de straal (K6): links 1 km, rechts 25 km. Pas bij loslaten wordt gefilterd.
        if (state.myLocation != null && state.selectedStore == null) {
            RadiusSlider(
                radiusKm = state.radiusKm,
                shownStores = state.stores.size,
                onRadiusChanged = viewModel::onRadiusChanged,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Onderaan: kaartje van de winkel waarop getikt werd
        state.selectedStore?.let { store ->
            Card(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            store.storeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = viewModel::onCloseStoreCard) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
                        }
                    }
                    store.bags.forEach { bag ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(bag.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    stringResource(R.string.map_bag_line, bag.price, bag.quantityLeft),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(onClick = { onOpenBag(bag.id) }) {
                                Text(stringResource(R.string.action_view))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Kaartje met een slider om de zoekstraal te kiezen. */
@Composable
private fun RadiusSlider(
    radiusKm: Int,
    shownStores: Int,
    onRadiusChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Tijdens het slepen schuift het bolletje vlot mee; pas bij loslaten passen we de kaart aan
    var sliderValue by remember(radiusKm) { mutableFloatStateOf(radiusKm.toFloat()) }

    Card(
        modifier.fillMaxWidth().padding(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                stringResource(R.string.map_radius_label, sliderValue.toInt(), shownStores),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                onValueChangeFinished = { onRadiusChanged(sliderValue.toInt()) },
                valueRange = MapUiState.MIN_RADIUS_KM.toFloat()..MapUiState.MAX_RADIUS_KM.toFloat(),
                steps = MapUiState.MAX_RADIUS_KM - MapUiState.MIN_RADIUS_KM - 1
            )
        }
    }
}

/** Klein kaartje bovenaan de kaart met een melding of een fout. */
@Composable
private fun InfoCard(text: String, isError: Boolean = false) {
    Card {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
