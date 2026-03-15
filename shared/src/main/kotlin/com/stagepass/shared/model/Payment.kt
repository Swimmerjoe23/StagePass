package com.stagepass.shared.model

import com.google.firebase.Timestamp

data class Payment(
    val id: String = "",
    val bookingId: String = "",
    val passengerId: String = "",
    val amount: Double = 0.0,
    val mpesaRef: String = "",
    val checkoutRequestId: String = "",
    val status: PaymentStatus = PaymentStatus.PENDING,
    val createdAt: Timestamp? = null
)
