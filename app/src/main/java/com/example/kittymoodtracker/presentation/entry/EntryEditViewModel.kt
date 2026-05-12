package com.example.kittymoodtracker.presentation.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.model.Attachment
import com.example.kittymoodtracker.domain.model.AttachmentType
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.repository.AuthRepository
import com.example.kittymoodtracker.domain.usecase.GetEntryUseCase
import com.example.kittymoodtracker.domain.usecase.SaveEntryUseCase
import com.example.kittymoodtracker.domain.usecase.SearchEntriesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class EntryEditState(
    val id: String = "",
    val title: String = "",
    val text: String = "",
    val emotion: Emotion = Emotion.NEUTRAL,
    val attachments: List<Attachment> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val isNew: Boolean = true,
    val titleError: String? = null
)

class EntryEditViewModel(
    private val getEntry: GetEntryUseCase,
    private val saveEntry: SaveEntryUseCase,
    private val authRepository: AuthRepository,
    private val searchEntries: SearchEntriesUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(EntryEditState(id = UUID.randomUUID().toString()))
    val state: StateFlow<EntryEditState> = _state.asStateFlow()

    fun load(id: String?) {
        if (id.isNullOrBlank()) return
        viewModelScope.launch {
            val e = getEntry(id) ?: return@launch
            _state.value = EntryEditState(
                id = e.id,
                title = e.title,
                text = e.text,
                emotion = e.emotion,
                attachments = e.attachments,
                createdAt = e.createdAt,
                isNew = false
            )
        }
    }

    fun setTitle(t: String) = _state.update { it.copy(title = t, titleError = null) }
    fun setText(t: String) = _state.update { it.copy(text = t) }
    fun setEmotion(e: Emotion) = _state.update { it.copy(emotion = e) }

    /**
     * Меняет дату записи, сохраняя время суток текущего createdAt.
     * dateStartOfDayMs — millis начала выбранного дня (как из DatePicker, UTC-полночь).
     */
    fun setDate(dateStartOfDayMs: Long) {
        _state.update { s ->
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = s.createdAt }
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val minute = cal.get(java.util.Calendar.MINUTE)
            val second = cal.get(java.util.Calendar.SECOND)
            val target = java.util.Calendar.getInstance().apply {
                timeInMillis = dateStartOfDayMs
                // DatePicker возвращает UTC-полночь — пересоберём в локальной TZ по году/месяцу/дню.
                val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                    .apply { timeInMillis = dateStartOfDayMs }
                set(java.util.Calendar.YEAR, utc.get(java.util.Calendar.YEAR))
                set(java.util.Calendar.MONTH, utc.get(java.util.Calendar.MONTH))
                set(java.util.Calendar.DAY_OF_MONTH, utc.get(java.util.Calendar.DAY_OF_MONTH))
                set(java.util.Calendar.HOUR_OF_DAY, hour)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, second)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            s.copy(createdAt = target.timeInMillis)
        }
    }

    fun addAttachment(
        type: AttachmentType,
        localUri: String,
        name: String?,
        mime: String?,
        sizeBytes: Long = 0,
        durationMs: Long = 0
    ) {
        val a = Attachment(
            id = UUID.randomUUID().toString(),
            entryId = _state.value.id,
            type = type,
            localUri = localUri,
            remoteUrl = null,
            mimeType = mime,
            name = name,
            sizeBytes = sizeBytes,
            durationMs = durationMs
        )
        _state.update { it.copy(attachments = it.attachments + a) }
    }

    fun removeAttachment(id: String) {
        _state.update { it.copy(attachments = it.attachments.filterNot { a -> a.id == id }) }
    }

    fun save(onDone: () -> Unit) {
        val s = _state.value
        val trimmedTitle = s.title.trim()

        // Валидация: пустое название
        if (trimmedTitle.isBlank()) {
            _state.update { it.copy(titleError = "Название не может быть пустым") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, titleError = null) }

            // Валидация: дублирующееся название (среди несинхронизированных с учётом текущей записи)
            val duplicates = searchEntries(trimmedTitle, null, null, null)
                .filter { it.id != s.id && it.title.trim().equals(trimmedTitle, ignoreCase = true) }
            if (duplicates.isNotEmpty()) {
                _state.update { it.copy(saving = false, titleError = "Запись с таким названием уже существует") }
                return@launch
            }

            val now = System.currentTimeMillis()
            val entry = Entry(
                id = s.id,
                ownerId = authRepository.currentUid().orEmpty(),
                title = trimmedTitle,
                text = s.text.trim(),
                emotion = s.emotion,
                createdAt = s.createdAt,
                updatedAt = now,
                attachments = s.attachments,
                synced = false,
                deleted = false
            )
            saveEntry(entry)
            _state.update { it.copy(saving = false, saved = true) }
            onDone()
        }
    }
}
