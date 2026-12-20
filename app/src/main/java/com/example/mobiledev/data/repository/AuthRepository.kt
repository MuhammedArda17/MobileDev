package com.example.mobiledev.data.repository

import com.example.mobiledev.data.model.User
import com.example.mobiledev.data.model.UserRole
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** De fouten die de gebruiker kan zien bij inloggen en registreren. Firebase-fouten worden hier naartoe vertaald (zie mapError), zodat de rest van de app Firebase niet moet kennen. */
sealed class AuthError : Exception() {
    object InvalidCredentials : AuthError()
    object EmailInUse : AuthError()
    object WeakPassword : AuthError()
    object Network : AuthError()
    object UserNotFound : AuthError()
    object ProfileMissing : AuthError()
    object Unknown : AuthError()
}

/** Alles rond aanmelden (A1 tot A4): registreren, inloggen, de rol opzoeken, wachtwoord resetten en uitloggen. De rol (klant of handelaar) staat in Firestore, collectie "users", met de uid als document-id. */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /** Uid van de ingelogde gebruiker, of null als niemand ingelogd is. */
    val currentUserId: String? get() = auth.currentUser?.uid

    /** Maakt een account in Firebase Auth en daarna het profiel (naam, e-mail, rol) in Firestore. Geeft de gekozen rol terug. */
    suspend fun register(name: String, email: String, password: String, role: UserRole): UserRole {
        try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: throw AuthError.Unknown
            val user = User(uid = uid, name = name, email = email, role = role.value)
            db.collection("users").document(uid).set(user).await()
            return role
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** Logt in met e-mail en wachtwoord en zoekt daarna de rol op, zodat de app het juiste startscherm toont. */
    suspend fun login(email: String, password: String): UserRole {
        try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: throw AuthError.Unknown
            return fetchRole(uid)
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** Wordt gebruikt bij het opstarten: ingelogd → meteen juiste startscherm (A2). */
    suspend fun getCurrentRole(): UserRole? {
        val uid = auth.currentUser?.uid ?: return null
        return try {
            fetchRole(uid)
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** Profiel van de ingelogde gebruiker (naam, e-mail, rol), of null als er niemand ingelogd is. */
    suspend fun getCurrentUser(): User? {
        val uid = auth.currentUser?.uid ?: return null
        return try {
            db.collection("users").document(uid).get().await().toObject(User::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** Stuurt een mail om het wachtwoord opnieuw in te stellen. */
    suspend fun sendPasswordReset(email: String) {
        try {
            auth.sendPasswordResetEmail(email).await()
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** Meldt de gebruiker af bij Firebase. */
    fun logout() = auth.signOut()

    /** Leest de rol uit het profiel in Firestore. Ontbreekt het profiel, dan volgt ProfileMissing. */
    private suspend fun fetchRole(uid: String): UserRole {
        val snapshot = db.collection("users").document(uid).get().await()
        return UserRole.fromValue(snapshot.getString("role")) ?: throw AuthError.ProfileMissing
    }

    /** Zet Firebase-fouten om naar onze AuthError. Een onbekende gebruiker geeft bewust dezelfde fout als een fout wachtwoord, zodat niemand kan nagaan welke e-mails bestaan. */
    private fun mapError(e: Exception): AuthError = when (e) {
        is AuthError -> e
        is FirebaseAuthInvalidCredentialsException -> AuthError.InvalidCredentials
        is FirebaseAuthInvalidUserException -> AuthError.InvalidCredentials // niet verklappen of e-mail bestaat
        is FirebaseAuthUserCollisionException -> AuthError.EmailInUse
        is FirebaseAuthWeakPasswordException -> AuthError.WeakPassword
        is FirebaseNetworkException -> AuthError.Network
        else -> AuthError.Unknown
    }
}