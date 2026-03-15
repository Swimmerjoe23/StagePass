package com.stagepass.shared.model

import com.google.firebase.Timestamp

data class Sacco(
    val id: String = "",
    val name: String = "",
    val licenseNumber: String = "",
    val contactPhone: String = "",
    val routeIds: List<String> = emptyList(),
    val driverIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)
