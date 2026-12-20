package com.example.mobiledev.data.model

/** De twee soorten gebruikers. [value] is wat in Firestore bewaard wordt. */
enum class UserRole(val value: String) {
    CUSTOMER("customer"),
    MERCHANT("merchant");

    companion object {
        /** Zet de tekst uit Firestore om naar een rol. Onbekend of leeg: null. */
        fun fromValue(value: String?): UserRole? = entries.firstOrNull { it.value == value }
    }
}

/** Het profiel van een gebruiker in Firestore (collectie "users"). Het document-id is de uid van Firebase Auth. */
data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = UserRole.CUSTOMER.value
)