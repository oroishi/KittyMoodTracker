package com.example.kittymoodtracker.data.remote

import com.example.kittymoodtracker.domain.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthDataSource {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    fun observe(): Flow<UserProfile?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toProfile()) }
        auth.addAuthStateListener(l)
        trySend(auth.currentUser?.toProfile())
        awaitClose { auth.removeAuthStateListener(l) }
    }

    suspend fun signIn(email: String, password: String): UserProfile {
        val res = auth.signInWithEmailAndPassword(email, password).await()
        return res.user?.toProfile() ?: error("Не удалось войти")
    }

    suspend fun signUp(email: String, password: String, name: String): UserProfile {
        val res = auth.createUserWithEmailAndPassword(email, password).await()
        val user = res.user ?: error("Не удалось зарегистрироваться")
        user.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(name).build()
        ).await()
        return user.toProfile().copy(name = name)
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    suspend fun sendEmailVerification() {
        val user = auth.currentUser ?: error("Нет активной сессии для отправки письма")
        user.sendEmailVerification().await()
    }

    suspend fun reloadCurrentUser(): UserProfile? {
        val user = auth.currentUser ?: return null
        user.reload().await()
        return auth.currentUser?.toProfile()
    }

    fun signOut() {
        auth.signOut()
    }

    fun currentUid(): String? = auth.currentUser?.uid
}

private fun com.google.firebase.auth.FirebaseUser.toProfile(): UserProfile = UserProfile(
    uid = uid,
    email = email,
    name = displayName ?: email?.substringBefore('@') ?: "Пользователь",
    emailVerified = isEmailVerified
)
