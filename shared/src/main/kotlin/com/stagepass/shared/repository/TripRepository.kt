package com.stagepass.shared.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.stagepass.shared.model.Trip
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TripRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_TRIPS)

    fun observeDriverTrips(driverId: String): Flow<List<Trip>> = callbackFlow {
        val listener = collection
            .whereEqualTo("driverId", driverId)
            .orderBy("startTime", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val trips = snapshot?.documents?.mapNotNull {
                    it.toObject(Trip::class.java)?.copy(id = it.id)
                } ?: emptyList()
                trySend(trips)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createTrip(trip: Trip): Resource<String> {
        return try {
            val doc = collection.add(trip.copy(startTime = Timestamp.now())).await()
            Resource.Success(doc.id)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to create trip", e)
        }
    }

    suspend fun endTrip(tripId: String, passengersServed: Int, revenue: Double): Resource<Unit> {
        return try {
            collection.document(tripId).update(
                mapOf(
                    "endTime" to Timestamp.now(),
                    "passengersServed" to passengersServed,
                    "revenue" to revenue
                )
            ).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to end trip", e)
        }
    }

    suspend fun getAllTrips(): Resource<List<Trip>> {
        return try {
            val snapshot = collection.orderBy("startTime", Query.Direction.DESCENDING).get().await()
            val trips = snapshot.documents.mapNotNull {
                it.toObject(Trip::class.java)?.copy(id = it.id)
            }
            Resource.Success(trips)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to get trips", e)
        }
    }
}
