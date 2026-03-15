package com.stagepass.shared.model

import com.google.firebase.Timestamp

data class Trip(
    val id: String = "",
    val driverId: String = "",
    val matatuId: String = "",
    val routeId: String = "",
    val routeName: String = "",
    val startTime: Timestamp? = null,
    val endTime: Timestamp? = null,
    val passengersServed: Int = 0,
    val revenue: Double = 0.0,
    val bookingIds: List<String> = emptyList()
)
