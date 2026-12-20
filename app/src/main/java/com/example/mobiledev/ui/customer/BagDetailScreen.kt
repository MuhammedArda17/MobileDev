package com.example.mobiledev.ui.customer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mobiledev.R
import com.example.mobiledev.ui.map.OsmMap
import com.example.mobiledev.ui.map.openRouteToStore
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.platform.LocalContext

/** Detailscherm van een pakket (K7) met aantal kiezen en "Reserveer" (K8) en de ophaalcode (K9). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BagDetailScreen(
    onBack: () -> Unit,
    onGoToOrders: () -> Unit,
    viewModel: BagDetailViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // K9: na het reserveren de ophaalcode tonen
    state.reservedCode?.let { code ->
        AlertDialog(
            onDismissRequest = viewModel::onCodeDialogClosed,
            title = { Text(stringResource(R.string.reservation_done_title)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.reservation_done_text), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    PickupCode(code)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onCodeDialogClosed()
                    onGoToOrders()
                }) { Text(stringResource(R.string.action_to_orders)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCodeDialogClosed) { Text(stringResource(R.string.action_close)) }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(state.storeName) },
                // CustomerHome houdt al rekening met de statusbalk: hier niet nog eens
                windowInsets = WindowInsets(0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    // K12: winkel als favoriet bewaren (hartje)
                    if (state.storeId.isNotBlank()) {
                        IconButton(onClick = viewModel::onToggleFavorite) {
                            Icon(
                                if (state.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (state.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite
                                ),
                                tint = if (state.isFavorite) MaterialTheme.colorScheme.error else LocalContentColor.current
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Foto
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                state.photo?.let {
                    Image(
                        bitmap = it,
                        contentDescription = stringResource(R.string.bag_photo_description),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Text(state.title, style = MaterialTheme.typography.headlineSmall)
            Text(state.storeName, style = MaterialTheme.typography.titleMedium)
            Text(
                if (state.ratingCount == 0) stringResource(R.string.rating_none)
                else stringResource(R.string.rating_summary, state.ratingAverage, state.ratingCount),
                style = MaterialTheme.typography.bodyMedium
            )
            state.address?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

            // Prijs met doorstreepte originele waarde
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    stringResource(R.string.price_format, state.price),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    stringResource(R.string.price_format, state.originalValue),
                    textDecoration = TextDecoration.LineThrough
                )
            }
            Text(stringResource(R.string.bag_pickup_window, state.pickupStart, state.pickupEnd))
            Text(stringResource(R.string.bag_left, state.quantityLeft))

            Text(stringResource(R.string.detail_description), style = MaterialTheme.typography.titleSmall)
            Text(state.description)

            // Kleine kaart met de winkel
            state.location?.let { location ->
                OsmMap(
                    center = location,
                    pin = location,
                    zoom = 16.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                // Extra feature: route naar de winkel in een kaarten-app
                OutlinedButton(
                    onClick = {
                        val opened = openRouteToStore(context, location, state.storeName)
                        if (!opened) viewModel.onRouteAppMissing()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Place, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_route))
                }
            }

            HorizontalDivider()

            if (state.isAvailable) {
                // K8: aantal kiezen (max. wat er nog is)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.detail_quantity), modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = viewModel::onDecreaseQuantity,
                        enabled = state.quantity > 1
                    ) { Text(stringResource(R.string.action_decrease)) }
                    Text(
                        state.quantity.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    OutlinedButton(
                        onClick = viewModel::onIncreaseQuantity,
                        enabled = state.quantity < state.quantityLeft
                    ) { Text(stringResource(R.string.action_increase)) }
                }
                Button(
                    onClick = viewModel::reserve,
                    enabled = !state.isReserving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isReserving) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.action_reserve, state.price * state.quantity))
                    }
                }
            } else {
                Text(
                    stringResource(R.string.detail_not_available),
                    color = MaterialTheme.colorScheme.error
                )
            }

            state.errorRes?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** De ophaalcode groot en goed leesbaar (de klant toont ze in de winkel). */
@Composable
fun PickupCode(code: String, modifier: Modifier = Modifier) {
    Text(
        code,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        fontSize = 32.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        letterSpacing = 6.sp
    )
}
