package com.example.test3.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

// sending feedback to database
class FeedbackRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * routeId: stable id like "GreatPoles", "Romanticism", "JewishWarsaw"
     * value: +1 for like, -1 for dislike
     */
    suspend fun voteRoute(routeId: String, value: Int) {
        require(value == 1 || value == -1) { "Vote value must be +1 or -1" }

        val uid = FirebaseAuthManager.currentUidOrNull()
            ?: FirebaseAuthManager.ensureSignedIn()

        val routeRef = db.collection("routes").document(routeId)
        val voteRef = routeRef.collection("votes").document(uid)

        db.runTransaction { tx ->
            val routeSnap = tx.get(routeRef)
            val voteSnap = tx.get(voteRef)

            val oldValue = voteSnap.getLong("value")?.toInt()
            if (oldValue == value) return@runTransaction null

            // Initialize counters once (only if doc doesn't exist)
            if (!routeSnap.exists()) {
                tx.set(routeRef, mapOf("likes" to 0L, "dislikes" to 0L))
            }

            // Remove previous vote
            when (oldValue) {
                1 -> tx.update(routeRef, "likes", FieldValue.increment(-1))
                -1 -> tx.update(routeRef, "dislikes", FieldValue.increment(-1))
            }

            // Apply new vote
            when (value) {
                1 -> tx.update(routeRef, "likes", FieldValue.increment(1))
                -1 -> tx.update(routeRef, "dislikes", FieldValue.increment(1))
            }

            tx.set(voteRef, mapOf("value" to value, "updatedAt" to FieldValue.serverTimestamp()))
            null
        }.await()
    }

    suspend fun votePlace(placeId: String, value: Int) {
        require(value == 1 || value == -1) { "Vote value must be +1 or -1" }

        val uid = FirebaseAuthManager.currentUidOrNull()
            ?: FirebaseAuthManager.ensureSignedIn()

        val placeRef = db.collection("places").document(placeId)
        val voteRef = placeRef.collection("votes").document(uid)

        db.runTransaction { tx ->
            val placeSnap = tx.get(placeRef)
            val voteSnap = tx.get(voteRef)

            val oldValue = voteSnap.getLong("value")?.toInt()
            if (oldValue == value) return@runTransaction null

            if (!placeSnap.exists()) {
                tx.set(placeRef, mapOf("likes" to 0L, "dislikes" to 0L))
            }

            when (oldValue) {
                1 -> tx.update(placeRef, "likes", FieldValue.increment(-1))
                -1 -> tx.update(placeRef, "dislikes", FieldValue.increment(-1))
            }

            when (value) {
                1 -> tx.update(placeRef, "likes", FieldValue.increment(1))
                -1 -> tx.update(placeRef, "dislikes", FieldValue.increment(1))
            }

            tx.set(voteRef, mapOf("value" to value, "updatedAt" to FieldValue.serverTimestamp()))
            null
        }.await()
    }

    // get data from database
    suspend fun getRouteStats(routeId: String): FeedbackStats {
        val snap = db.collection("routes").document(routeId).get().await()
        val likes = snap.getLong("likes") ?: 0L
        val dislikes = snap.getLong("dislikes") ?: 0L
        return FeedbackStats(likes, dislikes)
    }

    suspend fun getPlaceStats(placeId: String): FeedbackStats {
        val snap = db.collection("places").document(placeId).get().await()
        val likes = snap.getLong("likes") ?: 0L
        val dislikes = snap.getLong("dislikes") ?: 0L
        return FeedbackStats(likes, dislikes)
    }

    suspend fun getPlaceStatsBatch(placeIds: List<String>): Map<String, FeedbackStats> {
        if (placeIds.isEmpty()) return emptyMap()

        val result = mutableMapOf<String, FeedbackStats>()

        for (id in placeIds.distinct()) {
            val snap = db.collection("places").document(id).get().await()
            val likes = snap.getLong("likes") ?: 0L
            val dislikes = snap.getLong("dislikes") ?: 0L
            result[id] = FeedbackStats(likes, dislikes)
        }
        return result
    }
}

// get data from database
data class FeedbackStats(
    val likes: Long = 0,
    val dislikes: Long = 0
) {
    val total: Long get() = likes + dislikes
    val likePercent: Int get() = if (total == 0L) 0 else ((likes * 100) / total).toInt()
}