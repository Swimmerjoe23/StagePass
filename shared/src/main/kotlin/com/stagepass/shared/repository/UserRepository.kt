package com.stagepass.shared.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.stagepass.shared.model.User
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_USERS)

    suspend fun createOrUpdateUser(user: User): Resource<Unit> {
        return try {
            collection.document(user.id).set(user).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to save user", e)
        }
    }

    suspend fun getUser(userId: String): Resource<User> {
        return try {
            val doc = collection.document(userId).get().await()
            val user = doc.toObject(User::class.java) ?: return Resource.Error("User not found")
            Resource.Success(user.copy(id = doc.id))
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to get user", e)
        }
    }

    fun observeUser(userId: String): Flow<User?> = callbackFlow {
        val listener = collection.document(userId)
            .addSnapshotListener { snapshot, _ ->
                trySend(snapshot?.toObject(User::class.java)?.copy(id = snapshot.id))
            }
        awaitClose { listener.remove() }
    }

    suspend fun updateFcmToken(userId: String, token: String): Resource<Unit> {
        return try {
            collection.document(userId).update("fcmToken", token).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update token", e)
        }
    }

    suspend fun getAllDrivers(): Resource<List<User>> {
        return try {
            val snapshot = collection.whereEqualTo("role", "DRIVER").get().await()
            val drivers = snapshot.documents.mapNotNull {
                it.toObject(User::class.java)?.copy(id = it.id)
            }
            Resource.Success(drivers)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to get drivers", e)
        }
    }

    fun observeAllDrivers(): Flow<List<User>> = callbackFlow {
        val listener = collection.whereEqualTo("role", "DRIVER")
            .addSnapshotListener { snapshot, _ ->
                val drivers = snapshot?.documents?.mapNotNull {
                    it.toObject(User::class.java)?.copy(id = it.id)
                } ?: emptyList()
                trySend(drivers)
            }
        awaitClose { listener.remove() }
    }

    suspend fun setDriverApproved(driverId: String, approved: Boolean): Resource<Unit> {
        return try {
            collection.document(driverId).update("isApproved", approved).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update driver approval", e)
        }
    }
}
