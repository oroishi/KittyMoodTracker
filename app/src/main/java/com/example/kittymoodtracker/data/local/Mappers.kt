package com.example.kittymoodtracker.data.local

import com.example.kittymoodtracker.domain.model.Attachment
import com.example.kittymoodtracker.domain.model.AttachmentType
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry

fun EntryWithAttachments.toDomain(): Entry = Entry(
    id = entry.id,
    ownerId = entry.ownerId,
    title = entry.title,
    text = entry.text,
    emotion = Emotion.safeValueOf(entry.emotion),
    createdAt = entry.createdAt,
    updatedAt = entry.updatedAt,
    attachments = attachments.map { it.toDomain() },
    synced = entry.synced,
    deleted = entry.deleted
)

fun AttachmentEntity.toDomain(): Attachment = Attachment(
    id = id,
    entryId = entryId,
    type = runCatching { AttachmentType.valueOf(type) }.getOrDefault(AttachmentType.FILE),
    localUri = localUri,
    remoteUrl = remoteUrl,
    mimeType = mimeType,
    name = name,
    sizeBytes = sizeBytes,
    durationMs = durationMs
)

fun Entry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    ownerId = ownerId,
    title = title,
    text = text,
    emotion = emotion.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
    synced = synced,
    deleted = deleted
)

fun Attachment.toEntity(): AttachmentEntity = AttachmentEntity(
    id = id,
    entryId = entryId,
    type = type.name,
    localUri = localUri,
    remoteUrl = remoteUrl,
    mimeType = mimeType,
    name = name,
    sizeBytes = sizeBytes,
    durationMs = durationMs
)
