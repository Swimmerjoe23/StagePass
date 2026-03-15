package com.stagepass.shared.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class Matatu(
    val id: String = "",
    val plateNumber: String = "",
    val capacity: Int = 14,
    val currentPassengers: Int = 0,
    val status: MatatuStatus = MatatuStatus.OFFLINE,
    val driverId: String = "",
    val routeId: String = "",
    val saccoId: String = "",
    val location: GeoPoint? = null,
    val lastUpdated: Timestamp? = null
) {
    val availableSeats: Int get() = (capacity - currentPassengers).coerceAtLeast(0)
    val isFull: Boolean get() = availableSeats <= 0
    val occupancyPercent: Float get() = if (capacity == 0) 0f else currentPassengers.toFloat() / capacity.toFloat()
}

enum class MatatuStatus { OFFLINE, ONLINE, FULL }
