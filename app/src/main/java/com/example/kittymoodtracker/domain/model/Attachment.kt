package com.example.kittymoodtracker.domain.model

enum class AttachmentType { IMAGE, VIDEO, AUDIO, FILE }

data class Attachment(
    val id: String,
    val entryId: String,
    val type: AttachmentType,
    val localUri: String?,
    val remoteUrl: String?,
    val mimeType: String?,
    val name: String?,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L
)
