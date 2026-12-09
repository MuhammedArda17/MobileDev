package com.example.mobiledev.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.mobiledev.R
import com.example.mobiledev.data.model.LatLon
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

/** Een marker voor een winkel op de kaart (K4). */
data class MapMarker(
    val id: String,        // bv. het winkel-id: dit krijg je terug in onMarkerClick
    val position: LatLon,
    val title: String
)

/**
 * Herbruikbare OSMDroid-kaart voor Compose.
 * - center: waar de kaart naartoe beweegt
 * - pin: waar de marker staat (null = geen marker)
 * - onTap: wordt opgeroepen als je op de kaart tikt (null = tikken doet niets)
 * - markers + onMarkerClick: een marker per winkel (K4)
 * - myLocation: blauwe stip op je eigen locatie (K4)
 * - radiusMeters: tekent een cirkel rond myLocation en zoomt erop in (K6, straal-slider)
 */
@Composable
fun OsmMap(
    center: LatLon,
    pin: LatLon?,
    modifier: Modifier = Modifier,
    zoom: Double = 16.0,
    onTap: ((LatLon) -> Unit)? = null,
    markers: List<MapMarker> = emptyList(),
    myLocation: LatLon? = null,
    radiusMeters: Double? = null,
    onMarkerClick: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)

    // De MapView maken we maar één keer (remember)
    val mapView = remember {
        MapView(context).apply {
            setTileSource(OsmConfig.TILE_SOURCE) // onze eigen kaartbron (zie OsmConfig)
            setMultiTouchControls(true) // inzoomen met twee vingers
            controller.setZoom(zoom)
            controller.setCenter(GeoPoint(center.lat, center.lon))

            // Tikken op de kaart opvangen (H1: pin zetten)
            overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    val handler = currentOnTap ?: return false
                    handler(LatLon(p.latitude, p.longitude))
                    return true
                }

                override fun longPressHelper(p: GeoPoint): Boolean = false
            }))

            // Slepen op de kaart = kaart verschuiven, niet het hele scherm scrollen
            setOnTouchListener { view, _ ->
                view.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }

    val marker = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            setInfoWindow(null) // geen tekstballon bij tikken op de marker
        }
    }

    // Blauwe stip voor je eigen locatie
    val myLocationMarker = remember {
        Marker(mapView).apply {
            icon = ContextCompat.getDrawable(context, R.drawable.ic_my_location)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
            setOnMarkerClickListener { _, _ -> true } // tikken op jezelf doet niets
        }
    }

    // De winkelmarkers die nu op de kaart staan (om ze bij een update te kunnen vervangen)
    val storeMarkers = remember { mutableListOf<Marker>() }

    // De cirkel die de gekozen straal toont
    val radiusCircle = remember {
        Polygon(mapView).apply {
            fillPaint.color = android.graphics.Color.argb(40, 46, 125, 50)
            outlinePaint.color = android.graphics.Color.argb(200, 46, 125, 50)
            outlinePaint.strokeWidth = 4f
            setOnClickListener { _, _, _ -> false } // tikken op de cirkel doet niets
        }
    }

    // Levenscyclus van de MapView volgen (verplicht voor OSMDroid)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(Unit) {
        onDispose { mapView.onDetach() } // opruimen als het scherm verdwijnt
    }

    // Als het centrum verandert: de kaart er vloeiend naartoe bewegen
    LaunchedEffect(center) {
        mapView.controller.animateTo(GeoPoint(center.lat, center.lon))
    }

    // Straal veranderd: de kaart zo zoomen dat de hele cirkel zichtbaar is
    LaunchedEffect(radiusMeters, myLocation) {
        if (radiusMeters != null && myLocation != null) {
            val box = BoundingBox.fromGeoPoints(
                Polygon.pointsAsCircle(GeoPoint(myLocation.lat, myLocation.lon), radiusMeters)
            )
            mapView.post { mapView.zoomToBoundingBox(box.increaseByScale(1.2f), true) }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            if (pin != null) {
                marker.position = GeoPoint(pin.lat, pin.lon)
                if (!view.overlays.contains(marker)) view.overlays.add(marker)
            } else {
                view.overlays.remove(marker)
            }

            // Winkelmarkers: oude weg, nieuwe erop (de lijst is realtime, K5)
            view.overlays.removeAll(storeMarkers)
            storeMarkers.clear()
            markers.forEach { item ->
                val storeMarker = Marker(view).apply {
                    position = GeoPoint(item.position.lat, item.position.lon)
                    title = item.title
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setInfoWindow(null) // we tonen zelf een kaartje in Compose
                    setOnMarkerClickListener { _, _ ->
                        currentOnMarkerClick?.invoke(item.id)
                        true
                    }
                }
                storeMarkers.add(storeMarker)
                view.overlays.add(storeMarker)
            }

            // Straalcirkel onder de markers tekenen
            view.overlays.remove(radiusCircle)
            if (radiusMeters != null && myLocation != null) {
                radiusCircle.points = Polygon.pointsAsCircle(GeoPoint(myLocation.lat, myLocation.lon), radiusMeters)
                view.overlays.add(0, radiusCircle)
            }

            // Eigen locatie altijd bovenaan tekenen
            view.overlays.remove(myLocationMarker)
            if (myLocation != null) {
                myLocationMarker.position = GeoPoint(myLocation.lat, myLocation.lon)
                view.overlays.add(myLocationMarker)
            }
            view.invalidate() // kaart opnieuw tekenen
        }
    )
}