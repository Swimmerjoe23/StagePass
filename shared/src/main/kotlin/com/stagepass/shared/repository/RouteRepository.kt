package com.stagepass.shared.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.stagepass.shared.model.Route
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_ROUTES)

    fun observeRoutes(): Flow<List<Route>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, _ ->
            val routes = snapshot?.documents?.mapNotNull {
                it.toObject(Route::class.java)?.copy(id = it.id)
            } ?: emptyList()
            trySend(routes)
        }
        awaitClose { listener.remove() }
    }

    suspend fun createRoute(route: Route): Resource<String> {
        return try {
            val doc = collection.add(route).await()
            Resource.Success(doc.id)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to create route", e)
        }
    }

    suspend fun updateRoute(route: Route): Resource<Unit> {
        return try {
            collection.document(route.id).set(route).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update route", e)
        }
    }

    suspend fun deleteRoute(routeId: String): Resource<Unit> {
        return try {
            collection.document(routeId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to delete route", e)
        }
    }
}
