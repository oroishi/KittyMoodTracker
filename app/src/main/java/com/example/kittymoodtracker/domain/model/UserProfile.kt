package com.example.kittymoodtracker.domain.model

data class UserProfile(
    val uid: String,
    val email: String?,
    val name: String,
    val emailVerified: Boolean = false
)
