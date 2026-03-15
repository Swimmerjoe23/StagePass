package com.stagepass.shared.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.stagepass.shared.model.Booking
import com.stagepass.shared.model.BookingStatus
import com.stagepass.shared.model.PaymentStatus
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookingRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_BOOKINGS)

    suspend fun createBooking(booking: Booking): Resource<String> {
        return try {
            val doc = collection.add(booking.copy(createdAt = Timestamp.now())).await()
            Resource.Success(doc.id)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to create booking", e)
        }
    }

    suspend fun updateBookingStatus(bookingId: String, status: BookingStatus): Resource<Unit> {
        return try {
            collection.document(bookingId).update(
                mapOf("status" to status.name, "updatedAt" to Timestamp.now())
            ).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update booking", e)
        }
    }

    suspend fun updatePaymentStatus(bookingId: String, paymentStatus: PaymentStatus): Resource<Unit> {
        return try {
            collection.document(bookingId).update("paymentStatus", paymentStatus.name).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update payment status", e)
        }
    }

    fun observePassengerBookings(passengerId: String): Flow<List<Booking>> = callbackFlow {
        val listener = collection
            .whereEqualTo("passengerId", passengerId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val bookings = snapshot?.documents?.mapNotNull {
                    it.toObject(Booking::class.java)?.copy(id = it.id)
                } ?: emptyList()
                trySend(bookings)
            }
        awaitClose { listener.remove() }
    }

    fun observeActiveBookingForPassenger(passengerId: String): Flow<Booking?> = callbackFlow {
        val listener = collection
            .whereEqualTo("passengerId", passengerId)
            .whereIn("status", listOf(BookingStatus.CONFIRMED.name, BookingStatus.BOARDED.name))
            .addSnapshotListener { snapshot, _ ->
                val booking = snapshot?.documents?.firstOrNull()?.let {
                    it.toObject(Booking::class.java)?.copy(id = it.id)
                }
                trySend(booking)
            }
        awaitClose { listener.remove() }
    }

    fun observeMatatuBookings(matatuId: String): Flow<List<Booking>> = callbackFlow {
        val listener = collection
            .whereEqualTo("matatuId", matatuId)
            .whereIn("status", listOf(BookingStatus.CONFIRMED.name, BookingStatus.BOARDED.name))
            .addSnapshotListener { snapshot, _ ->
                val bookings = snapshot?.documents?.mapNotNull {
                    it.toObject(Booking::class.java)?.copy(id = it.id)
                } ?: emptyList()
                trySend(bookings)
            }
        awaitClose { listener.remove() }
    }

    suspend fun getBooking(bookingId: String): Resource<Booking> {
        return try {
            val doc = collection.document(bookingId).get().await()
            val booking = doc.toObject(Booking::class.java)?.copy(id = doc.id)
                ?: return Resource.Error("Booking not found")
            Resource.Success(booking)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to get booking", e)
        }
    }
}
