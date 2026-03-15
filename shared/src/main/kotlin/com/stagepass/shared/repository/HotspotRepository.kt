package com.stagepass.shared.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.stagepass.shared.model.Hotspot
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HotspotRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_HOTSPOTS)

    fun observeHotspots(): Flow<List<Hotspot>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, _ ->
            val hotspots = snapshot?.documents?.mapNotNull {
                it.toObject(Hotspot::class.java)?.copy(id = it.id)
            } ?: emptyList()
            trySend(hotspots)
        }
        awaitClose { listener.remove() }
    }

    suspend fun createHotspot(hotspot: Hotspot): Resource<String> {
        return try {
            val doc = collection.add(hotspot).await()
            Resource.Success(doc.id)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to create hotspot", e)
        }
    }

    suspend fun updateHotspot(hotspot: Hotspot): Resource<Unit> {
        return try {
            collection.document(hotspot.id).set(hotspot).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update hotspot", e)
        }
    }

    suspend fun deleteHotspot(hotspotId: String): Resource<Unit> {
        return try {
            collection.document(hotspotId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to delete hotspot", e)
        }
    }
}
