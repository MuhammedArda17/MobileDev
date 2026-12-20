# Restje

Android-app tegen voedselverspilling, naar het voorbeeld van Too Good To Go.
Winkels bieden onverkochte pakketten aan met korting, klanten zoeken ze in de buurt, reserveren ze en halen ze op met een code.

Project voor **Mobile Development** aan AP Hogeschool (bachelor IT Software, Toegepaste Informatica).

**Groep 18:** Muhammed Arda Gurkan en Youssef Allaoui

## Wat kan de app?

### Klant
- Registreren, inloggen, wachtwoord vergeten
- **Ontdekken:** pakketten in de buurt, gesorteerd op afstand, met foto, prijs, ophaalvenster en aantal over
- **Filters:** maximale afstand (1, 5, 10 km) en categorie (bakker, supermarkt, restaurant, ...)
- **Zoeken** op pakket, winkel of beschrijving
- **Kaart:** eigen locatie en een marker per winkel, tik voor de details; met een **straal-slider** (1 tot 25 km) die de winkels binnen je straal toont
- **Pakketdetail:** foto, info, kleine kaart, aantal kiezen en reserveren
- **Route naar de winkel** in een kaarten-app
- **Ophaalcode** na het reserveren
- **Bestellingen:** actieve en vroegere bestellingen, ook offline, annuleren zolang het ophaalvenster niet begonnen is
- **Favoriete winkels**
- **Beoordelingen:** na het ophalen geef je de winkel 1 tot 5 sterren en een opmerking; de gemiddelde score staat in het pakketdetail
- **Profiel:** gegevens, themakeuze (licht, donker of zoals het toestel) en uitloggen

### Handelaar
- Eigen winkel registreren: pin op de kaart, adres wordt automatisch ingevuld
- Pakketten aanmaken met foto, prijs, ophaalvenster en aantal
- Pakketten bewerken en offline/online zetten (titel en ophaaluur zijn vergrendeld zodra er reservaties zijn)
- Ophaalcode van een klant controleren
- Profiel en uitloggen

## Technologie

| Onderdeel | Gebruikt |
|---|---|
| Taal en UI | Kotlin, Jetpack Compose (Material 3) |
| Architectuur | MVVM: Compose-scherm, ViewModel met `StateFlow<UiState>`, repository |
| Navigatie | Navigation Compose, bottom navigation voor de klant |
| Backend | Firebase Authentication en Cloud Firestore (realtime updates) |
| Lokale opslag | Room (adressen, bestellingen offline, favorieten) en SharedPreferences (thema) |
| Kaart | OSMDroid |
| Adres uit locatie | Nominatim (reverse geocoding) via Retrofit |
| Tests | JUnit (unit tests) |

Minimale Android-versie: 8.0 (API 26).

## Mappenstructuur

```
app/src/main/java/com/example/mobiledev/
  data/
    local/        Room (database, DAO's) en ThemePreferences
    model/        Dataklassen: User, Store, Bag, Reservation, Review
    remote/       Retrofit-API voor Nominatim
    repository/   Toegang tot Firestore, Room en locatie
  ui/
    auth/         Login, registreren, wachtwoord vergeten
    customer/     Ontdekken, Kaart, Bestellingen, Favorieten, pakketdetail
    merchant/     Mijn winkel, mijn pakketten, pakket maken/bewerken, code controleren
    profile/      Profielscherm en themakeuze
    location/     Locatie en toestemming
    map/          Herbruikbare OSMDroid-kaart en route-knop
    common/       Gedeelde onderdelen
    navigation/   Routes en NavHost
    theme/        Kleuren en thema
  util/           Hulpfuncties (afbeeldingen, netwerk)
```

Elk scherm heeft een eigen `UiState` en `ViewModel`. Het scherm bevat zelf geen logica.

## De app starten

1. **Open** de map in Android Studio.
2. **Firebase:** maak een project aan met Authentication (e-mail en wachtwoord) en Cloud Firestore. Voeg een Android-app toe met pakketnaam `com.example.mobiledev` en zet het bestand `google-services.json` in de map `app/`.
3. **Firestore-regels:** kopieer de inhoud van `firestore.rules` naar Firebase Console, Firestore Database, Rules, en klik op Publish.
4. **Start** de app op een emulator of toestel (API 26 of hoger).
5. **Locatie:** geef de app toestemming voor locatie. Op een emulator stel je een locatie in via de Extended controls (de drie puntjes).

## Tests

```
.\gradlew test
```

Er zijn unit tests voor de zoekfunctie, de themakeuze, de toestand van de kaart en de gemiddelde score van beoordelingen.

## Werkwijze

We werkten met een wekelijkse planning (zie `Planning_Mobile_Development.xlsx`) en verdeelden de onderdelen over twee personen. Wijzigingen gaan via Git naar de `main`-branch.
