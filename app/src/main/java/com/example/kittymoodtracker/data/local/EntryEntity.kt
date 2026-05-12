package com.example.kittymoodtracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val text: String,
    val emotion: String,
    val createdAt: Long,
    val updatedAt: Long,
    val synced: Boolean,
    val deleted: Boolean
)
