package com.example.mobiledev.data.repository

import com.example.mobiledev.data.model.LatLon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * De huidige of gekozen locatie van de klant, gedeeld tussen de tabbladen
 * "Ontdekken" en "Kaart". Zo moet de klant zijn locatie maar één keer kiezen.
 * (Enkel in het geheugen: na het herstarten van de app wordt ze opnieuw bepaald.)
 */
object CustomerLocation {
    private val _current = MutableStateFlow<LatLon?>(null)
    val current: StateFlow<LatLon?> = _current.asStateFlow()

    /** Bewaart de locatie van de klant, zodat Ontdekken en Kaart dezelfde locatie gebruiken. */
    fun set(point: LatLon) {
        _current.value = point
    }
}
