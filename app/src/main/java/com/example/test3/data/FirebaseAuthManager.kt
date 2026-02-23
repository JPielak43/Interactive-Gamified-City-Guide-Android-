package com.example.test3.data

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

object FirebaseAuthManager {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    suspend fun ensureSignedIn(): String {
        val current = auth.currentUser
        if (current != null) return current.uid

        val result = auth.signInAnonymously().await()
        return result.user?.uid
            ?: error("Anonymous sign-in failed: user is null")
    }

    fun currentUidOrNull(): String? {
        return auth.currentUser?.uid
    }
}