package com.stagepass.shared.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.stagepass.shared.model.Sacco
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SaccoRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_SACCOS)

    fun observeSaccos(): Flow<List<Sacco>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, _ ->
            val saccos = snapshot?.documents?.mapNotNull {
                it.toObject(Sacco::class.java)?.copy(id = it.id)
            } ?: emptyList()
            trySend(saccos)
        }
        awaitClose { listener.remove() }
    }

    suspend fun createSacco(sacco: Sacco): Resource<String> {
        return try {
            val doc = collection.add(sacco).await()
            Resource.Success(doc.id)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to create SACCO", e)
        }
    }

    suspend fun updateSacco(sacco: Sacco): Resource<Unit> {
        return try {
            collection.document(sacco.id).set(sacco).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update SACCO", e)
        }
    }

    suspend fun deleteSacco(saccoId: String): Resource<Unit> {
        return try {
            collection.document(saccoId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to delete SACCO", e)
        }
    }
}
