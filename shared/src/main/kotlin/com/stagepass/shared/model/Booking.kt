package com.stagepass.shared.model

import com.google.firebase.Timestamp

data class Booking(
    val id: String = "",
    val passengerId: String = "",
    val matatuId: String = "",
    val hotspotId: String = "",
    val routeId: String = "",
    val status: BookingStatus = BookingStatus.PENDING,
    val fare: Double = 0.0,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
    val routeName: String = "",
    val plateNumber: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

enum class BookingStatus { PENDING, CONFIRMED, BOARDED, COMPLETED, CANCELLED }
enum class PaymentMethod { MPESA, CASH }
enum class PaymentStatus { PENDING, PAID, FAILED }
