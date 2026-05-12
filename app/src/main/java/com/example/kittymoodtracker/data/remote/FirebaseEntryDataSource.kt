package com.example.kittymoodtracker.data.remote

import android.util.Log
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseEntryDS"
private const val FIRESTORE_OP_TIMEOUT_MS = 15_000L

/**
 * Синхронизирует только текстовые данные записей (id, title, text, emotion,
 * timestamps, deleted). Вложения (фото, аудио, файлы) хранятся только локально
 * и НЕ загружаются в Firebase Storage.
 */
class FirebaseEntryDataSource {

    private fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    suspend fun pushEntry(entry: Entry): Result<Entry> = runCatching {
        val fs = firestore()
        val data = mapOf(
            "id"        to entry.id,
            "ownerId"   to entry.ownerId,
            "title"     to entry.title,
            "text"      to entry.text,
            "emotion"   to entry.emotion.name,
            "createdAt" to entry.createdAt,
            "updatedAt" to entry.updatedAt,
            "deleted"   to entry.deleted
        )
        withTimeout(FIRESTORE_OP_TIMEOUT_MS) {
            fs.collection("users").document(entry.ownerId)
                .collection("entries").document(entry.id)
                .set(data).await()
        }
        entry.copy(synced = true)
    }.onFailure {
        Log.w(TAG, "pushEntry failed: ${it::class.simpleName}: ${it.message}", it)
    }

    /**
     * Кидает исключение при ошибке — раньше тихо возвращал emptyList(), из-за чего
     * sync рапортовал «pulled: 0» вместо реальной причины (PERMISSION_DENIED,
     * NOT_FOUND из-за несозданной БД, UNAVAILABLE при отсутствии сети и т.д.).
     */
    suspend fun pullAll(ownerId: String): List<Entry> {
        val fs = firestore()
        val snap = try {
            withTimeout(FIRESTORE_OP_TIMEOUT_MS) {
                fs.collection("users").document(ownerId)
                    .collection("entries").get().await()
            }
        } catch (t: Throwable) {
            Log.e(TAG, "pullAll failed: ${t::class.simpleName}: ${t.message}", t)
            throw t
        }
        return snap.documents.mapNotNull { it.toEntry() }
    }
}

private fun com.google.firebase.firestore.DocumentSnapshot.toEntry(): Entry? {
    val id = getString("id") ?: return null
    return Entry(
        id = id,
        ownerId = getString("ownerId") ?: "",
        title = getString("title") ?: "",
        text = getString("text") ?: "",
        emotion = Emotion.safeValueOf(getString("emotion")),
        createdAt = getLong("createdAt") ?: 0L,
        updatedAt = getLong("updatedAt") ?: 0L,
        attachments = emptyList(),  // файлы не синхронизируются
        synced = true,
        deleted = getBoolean("deleted") ?: false
    )
}
