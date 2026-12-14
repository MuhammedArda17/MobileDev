package com.example.mobiledev.ui.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.mobiledev.data.model.LatLon
import java.util.Locale

/**
 * Extra feature: route naar de winkel.
 * We openen een "geo:"-link: Android laat de klant zelf kiezen met welke kaarten-app
 * (Google Maps, OsmAnd, Waze, ...). Zo hoeven wij zelf geen route te berekenen.
 * Staat er geen kaarten-app op het toestel? Dan openen we OpenStreetMap in de browser.
 *
 * @return false als er helemaal niets kon geopend worden (dan toont het scherm een melding)
 */
fun openRouteToStore(context: Context, location: LatLon, storeName: String): Boolean {
    // Locale.US: altijd een punt in de coördinaten, nooit een komma
    val coords = String.format(Locale.US, "%.6f,%.6f", location.lat, location.lon)
    val geoUri = Uri.parse("geo:$coords?q=$coords(${Uri.encode(storeName)})")
    val webUri = Uri.parse(
        String.format(
            Locale.US, "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=17/%.6f/%.6f",
            location.lat, location.lon, location.lat, location.lon
        )
    )
    for (uri in listOf(geoUri, webUri)) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (e: ActivityNotFoundException) {
            // geen app voor deze link: probeer de volgende
        }
    }
    return false
}
