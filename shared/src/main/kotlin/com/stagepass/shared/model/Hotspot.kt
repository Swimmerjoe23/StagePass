package com.stagepass.shared.model

import com.google.firebase.firestore.GeoPoint

data class Hotspot(
    val id: String = "",
    val name: String = "",
    val location: GeoPoint? = null,
    val routeIds: List<String> = emptyList(),
    val description: String = ""
)
