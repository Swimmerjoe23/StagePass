package com.stagepass.shared.model

import com.google.firebase.Timestamp

data class User(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.PASSENGER,
    val profileImageUrl: String = "",
    val fcmToken: String = "",
    val isApproved: Boolean = true,
    val createdAt: Timestamp? = null
)

enum class UserRole { PASSENGER, DRIVER, ADMIN }
