package com.example.kittymoodtracker.domain.model

data class Entry(
    val id: String,
    val ownerId: String,
    val title: String,
    val text: String,
    val emotion: Emotion,
    val createdAt: Long,
    val updatedAt: Long,
    val attachments: List<Attachment> = emptyList(),
    val synced: Boolean = false,
    val deleted: Boolean = false
)
