package com.stagepass.shared.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.stagepass.shared.model.Payment
import com.stagepass.shared.model.PaymentStatus
import com.stagepass.shared.util.Constants
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection(Constants.COLLECTION_PAYMENTS)

    suspend fun createPayment(payment: Payment): Resource<String> {
        return try {
            val doc = collection.add(payment.copy(createdAt = Timestamp.now())).await()
            Resource.Success(doc.id)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to create payment", e)
        }
    }

    suspend fun updatePaymentStatus(
        paymentId: String,
        status: PaymentStatus,
        mpesaRef: String = ""
    ): Resource<Unit> {
        return try {
            val updates = mutableMapOf<String, Any>("status" to status.name)
            if (mpesaRef.isNotEmpty()) updates["mpesaRef"] = mpesaRef
            collection.document(paymentId).update(updates).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to update payment", e)
        }
    }
}
