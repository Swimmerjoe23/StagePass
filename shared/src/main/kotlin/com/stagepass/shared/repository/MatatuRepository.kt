package com.stagepass.shared.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.stagepass.shared.model.Matatu
import com.stagepass.shared.model.MatatuStatus
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MatatuRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_MATATUS)

    fun observeOnlineMatatus(): Flow<List<Matatu>> = callbackFlow {
        val listener = collection
            .whereNotEqualTo("status", MatatuStatus.OFFLINE.name)
            .addSnapshotListener { snapshot, _ ->
                val matatus = snapshot?.documents?.mapNotNull {
                    it.toObject(Matatu::class.java)?.copy(id = it.id)
                } ?: emptyList()
                trySend(matatus)
            }
        awaitClose { listener.remove() }
    }

    fun observeAllMatatus(): Flow<List<Matatu>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, _ ->
            val matatus = snapshot?.documents?.mapNotNull {
                it.toObject(Matatu::class.java)?.copy(id = it.id)
            } ?: emptyList()
            trySend(matatus)
        }
        awaitClose { listener.remove() }
    }

    suspend fun getMatatuByDriver(driverId: String): Resource<Matatu?> {
        return try {
            val result = collection.whereEqualTo("driverId", driverId).get().await()
            val matatu = result.documents.firstOrNull()?.let {
                it.toObject(Matatu::class.java)?.copy(id = it.id)
            }
            Resource.Success(matatu)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to get matatu", e)
        }
    }

    suspend fun updateStatus(matatuId: String, status: MatatuStatus): Resource<Unit> {
        return try {
            collection.document(matatuId).update("status", status.name).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update status", e)
        }
    }

    suspend fun updatePassengerCount(matatuId: String, count: Int, capacity: Int): Resource<Unit> {
        return try {
            val status = if (count >= capacity) MatatuStatus.FULL.name else MatatuStatus.ONLINE.name
            collection.document(matatuId).update(
                mapOf("currentPassengers" to count, "status" to status)
            ).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update count", e)
        }
    }

    suspend fun updateLocation(matatuId: String, location: GeoPoint): Resource<Unit> {
        return try {
            collection.document(matatuId).update(
                mapOf("location" to location, "lastUpdated" to Timestamp.now())
            ).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update location", e)
        }
    }

    suspend fun createMatatu(matatu: Matatu): Resource<String> {
        return try {
            val doc = collection.add(matatu).await()
            Resource.Success(doc.id)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to create matatu", e)
        }
    }

    suspend fun deleteMatatu(matatuId: String): Resource<Unit> {
        return try {
            collection.document(matatuId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to delete matatu", e)
        }
    }
}
