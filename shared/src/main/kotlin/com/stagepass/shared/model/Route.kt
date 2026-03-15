package com.stagepass.shared.model

data class Route(
    val id: String = "",
    val name: String = "",
    val hotspotIds: List<String> = emptyList(),
    val fare: Double = 0.0,
    val description: String = ""
)
