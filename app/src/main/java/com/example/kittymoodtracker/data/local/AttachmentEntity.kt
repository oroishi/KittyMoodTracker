package com.example.kittymoodtracker.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("entryId")]
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val type: String,
    val localUri: String?,
    val remoteUrl: String?,
    val mimeType: String?,
    val name: String?,
    val sizeBytes: Long,
    val durationMs: Long
)
