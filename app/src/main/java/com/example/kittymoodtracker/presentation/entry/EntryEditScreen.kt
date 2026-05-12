package com.example.kittymoodtracker.presentation.entry

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.kittymoodtracker.data.local.account.AccountFiles
import com.example.kittymoodtracker.domain.model.Attachment
import com.example.kittymoodtracker.domain.model.AttachmentType
import com.example.kittymoodtracker.presentation.components.CameraCapture
import com.example.kittymoodtracker.presentation.components.EmotionPicker
import com.example.kittymoodtracker.util.AudioPlayer
import com.example.kittymoodtracker.util.AudioRecorder
import com.example.kittymoodtracker.util.DateUtils
import com.example.kittymoodtracker.util.FileUtils
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditScreen(
    entryId: String?,
    viewModel: EntryEditViewModel,
    accountFiles: AccountFiles,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(entryId) { viewModel.load(entryId) }

    var showCamera by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var amplitude by remember { mutableStateOf(0f) }
    var lastRecordedUri by remember { mutableStateOf<String?>(null) }
    var audioPlaying by remember { mutableStateOf(false) }
    val audioPlayer = remember { AudioPlayer() }
    val recorder = remember(accountFiles.accountId) { AudioRecorder(context, accountFiles) }

    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {}
            val name = FileUtils.queryName(context, uri)
            val mime = context.contentResolver.getType(uri)
            val type = when {
                mime?.startsWith("image/") == true -> AttachmentType.IMAGE
                mime?.startsWith("video/") == true -> AttachmentType.VIDEO
                mime?.startsWith("audio/") == true -> AttachmentType.AUDIO
                else -> AttachmentType.FILE
            }
            // Copy locally to avoid permission lapses
            val saved = runCatching {
                FileUtils.copyToInternal(context, accountFiles, uri, "import")
            }.getOrNull()
            // Используем android.net.Uri.fromFile() для совместимости с Coil
            val finalUri = saved?.takeIf { it.exists() && it.length() > 0 }
                ?.let { Uri.fromFile(it).toString() }
                ?: uri.toString()
            viewModel.addAttachment(
                type = type,
                localUri = finalUri,
                name = name ?: "file",
                mime = mime
            )
        }
    }

    val recordAudioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                recorder.start()
                recording = true
            } catch (_: Throwable) { recording = false }
        }
    }

    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) showCamera = true }

    LaunchedEffect(recording) {
        while (recording) {
            amplitude = (recorder.amplitude().coerceAtMost(32767)) / 32767f
            delay(60)
        }
    }

    if (showCamera) {
        CameraCapture(
            accountFiles = accountFiles,
            onCaptured = { file ->
                viewModel.addAttachment(
                    type = AttachmentType.IMAGE,
                    localUri = Uri.fromFile(file).toString(),
                    name = file.name,
                    mime = "image/jpeg"
                )
                showCamera = false
            },
            onClose = { showCamera = false }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                title = { Text(if (state.isNew) "Новая запись" else "Редактирование") },
                actions = {
                    IconButton(onClick = { viewModel.save(onDone) }, enabled = !state.saving) {
                        Icon(Icons.Default.Check, "Сохранить")
                    }
                }
            )
        }
    ) { padding ->
        val capturedUri = lastRecordedUri
        val showPlayer = !recording && capturedUri != null
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::setTitle,
                    label = { Text("Заголовок") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = state.titleError != null,
                    supportingText = state.titleError?.let { { Text(it) } }
                )
            }
            item {
                OutlinedTextField(
                    value = state.text,
                    onValueChange = viewModel::setText,
                    label = { Text("Что у вас на душе?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            }
            item {
                Text("Дата записи", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(DateUtils.formatDay(state.createdAt))
                    }
                }
            }
            item {
                Text("Эмоция", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                EmotionPicker(selected = state.emotion, onSelect = viewModel::setEmotion)
            }
            item {
                Text("Вложения", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AttachActionButton(
                        title = "Камера",
                        icon = Icons.Default.PhotoCamera
                    ) {
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    }
                    AttachActionButton(
                        title = "Файл",
                        icon = Icons.Default.AttachFile
                    ) {
                        pickFile.launch(arrayOf("*/*"))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AttachActionButton(
                        title = if (recording) "Стоп" else "Голос",
                        icon = if (recording) Icons.Default.Stop else Icons.Default.Mic
                    ) {
                        if (recording) {
                            recording = false
                            val file = recorder.stop()
                            if (file != null) {
                                val uri = Uri.fromFile(file).toString()
                                lastRecordedUri = uri
                                audioPlaying = false
                                audioPlayer.stop()
                                viewModel.addAttachment(
                                    type = AttachmentType.AUDIO,
                                    localUri = uri,
                                    name = file.name,
                                    mime = "audio/mp4",
                                    sizeBytes = file.length()
                                )
                            }
                        } else {
                            recordAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }
                if (recording) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { amplitude },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Идёт запись...",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            // Мини-плеер для только что записанного аудио
            if (showPlayer && capturedUri != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🎙", fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Прослушать запись",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            IconButton(onClick = {
                                audioPlayer.togglePlayback(capturedUri) {
                                    audioPlaying = false
                                }
                                audioPlaying = audioPlayer.isPlaying
                            }) {
                                Icon(
                                    imageVector = if (audioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (audioPlaying) "Пауза" else "Воспроизвести"
                                )
                            }
                        }
                    }
                }
            }
            items(state.attachments, key = { it.id }) { att ->
                AttachmentChip(att) { viewModel.removeAttachment(att.id) }
            }
        }
    }

    if (showDatePicker) {
        val nowMs = System.currentTimeMillis()
        val todayEndUtc = remember(nowMs) {
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = nowMs
                set(java.util.Calendar.HOUR_OF_DAY, 23)
                set(java.util.Calendar.MINUTE, 59)
                set(java.util.Calendar.SECOND, 59)
                set(java.util.Calendar.MILLISECOND, 999)
            }
            cal.timeInMillis
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.createdAt,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= todayEndUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let(viewModel::setDate)
                    showDatePicker = false
                }) { Text("ОК") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            },
            colors = DatePickerDefaults.colors()
        ) {
            DatePicker(state = pickerState)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (recording) recorder.cancel()
            audioPlayer.release()
        }
    }
}

@Composable
private fun AttachActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .clickable { onClick() }
            .padding(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(title)
        }
    }
}

@Composable
private fun AttachmentChip(att: Attachment, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val model: Any? = run {
                    val uri = att.localUri ?: att.remoteUrl ?: return@run null
                    if (uri.startsWith("file:///")) {
                        val path = Uri.parse(uri).path ?: return@run uri
                        val file = java.io.File(path)
                        if (file.exists() && file.length() > 0) file else null
                    } else if (uri.startsWith("/")) {
                        val file = java.io.File(uri)
                        if (file.exists() && file.length() > 0) file else null
                    } else uri
                }
                when (att.type) {
                    AttachmentType.IMAGE -> AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    AttachmentType.VIDEO -> {
                        if (model != null) {
                            AsyncImage(
                                model = model,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("▶", fontSize = 20.sp)
                        }
                    }
                    AttachmentType.AUDIO -> Text("🎙", fontSize = 24.sp)
                    AttachmentType.FILE -> Text("📄", fontSize = 24.sp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(att.name ?: att.type.name, maxLines = 1, fontWeight = FontWeight.SemiBold)
                Text(
                    "${att.type.name} • ${att.mimeType ?: ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) { Icon(Icons.Default.Close, "Удалить") }
        }
    }
}
