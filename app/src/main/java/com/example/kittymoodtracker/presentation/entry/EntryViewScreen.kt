package com.example.kittymoodtracker.presentation.entry

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.kittymoodtracker.domain.model.Attachment
import com.example.kittymoodtracker.domain.model.AttachmentType
import com.example.kittymoodtracker.presentation.components.EmotionGlyphInCircle
import com.example.kittymoodtracker.presentation.components.EmotionTag
import com.example.kittymoodtracker.util.AudioPlayer
import com.example.kittymoodtracker.util.DateUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryViewScreen(
    entryId: String,
    viewModel: EntryViewViewModel,
    onEdit: () -> Unit,
    onBack: () -> Unit
) {
    val entry by viewModel.entry.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(entryId) { viewModel.load(entryId) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                title = { Text("Запись") },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Редактировать") }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, "Удалить")
                    }
                }
            )
        }
    ) { padding ->
        val e = entry ?: run {
            Box(Modifier.padding(padding).fillMaxSize(), Alignment.Center) {
                Text("Загрузка...")
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(50))
                            .background(e.emotion.composeColor().copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        EmotionGlyphInCircle(emotion = e.emotion, containerSizeDp = 56)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = e.title.ifBlank { "Без названия" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            DateUtils.formatDayTime(e.createdAt),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { EmotionTag(e.emotion) }
            item {
                Text(
                    text = e.text.ifBlank { "(текста нет)" },
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (e.attachments.isNotEmpty()) {
                item {
                    Text("Вложения", fontWeight = FontWeight.SemiBold)
                }
                items(e.attachments, key = { it.id }) { att ->
                    AttachmentItem(att)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(entryId, onBack)
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            },
            title = { Text("Удалить запись?") },
            text = { Text("Это действие нельзя отменить.") }
        )
    }
}

/** Возвращает модель для Coil: предпочитаем File для локальных URI (стабильнее). */
private fun attachmentCoilModel(att: Attachment): Any? {
    val uri = att.localUri ?: att.remoteUrl ?: return null
    if (uri.startsWith("file:///")) {
        val path = Uri.parse(uri).path ?: return uri
        val file = File(path)
        if (file.exists() && file.length() > 0) return file
    }
    if (uri.startsWith("/")) {
        val file = File(uri)
        if (file.exists() && file.length() > 0) return file
    }
    return uri  // content:// или https://
}

/** Конвертирует локальный file:// URI в content:// через FileProvider для Intent. */
private fun attachmentShareUri(context: android.content.Context, att: Attachment): Uri? {
    val uriStr = att.localUri ?: att.remoteUrl ?: return null
    return if (uriStr.startsWith("file:///")) {
        val path = Uri.parse(uriStr).path ?: return Uri.parse(uriStr)
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(path))
        }.getOrElse { Uri.parse(uriStr) }
    } else {
        Uri.parse(uriStr)
    }
}

@Composable
private fun AttachmentItem(att: Attachment) {
    val context = LocalContext.current

    // Для AUDIO — встроенный плеер
    if (att.type == AttachmentType.AUDIO) {
        val audioPlayer = remember { AudioPlayer() }
        var isPlaying by remember { mutableStateOf(false) }
        DisposableEffect(att.id) {
            onDispose { audioPlayer.release() }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎙", fontSize = 24.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(att.name ?: "Аудиозапись", fontWeight = FontWeight.SemiBold)
                    Text(
                        att.mimeType ?: "audio/mp4",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    val uriStr = att.localUri ?: att.remoteUrl ?: return@IconButton
                    audioPlayer.togglePlayback(uriStr) { isPlaying = false }
                    isPlaying = audioPlayer.isPlaying
                }) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Пауза" else "Воспроизвести"
                    )
                }
                IconButton(onClick = {
                    val shareUri = attachmentShareUri(context, att) ?: return@IconButton
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(shareUri, att.mimeType ?: "audio/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(intent) }
                }) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = "Открыть в плеере"
                    )
                }
            }
        }
        return
    }

    // IMAGE, VIDEO, FILE — открывать во внешнем приложении
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val shareUri = attachmentShareUri(context, att) ?: return@clickable
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(shareUri, att.mimeType ?: "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { context.startActivity(intent) }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val model = attachmentCoilModel(att)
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
                            Text("▶", fontSize = 28.sp)
                        }
                    }
                    else -> Text("📄", fontSize = 32.sp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(att.name ?: att.type.name, fontWeight = FontWeight.SemiBold)
                Text(
                    att.mimeType ?: att.type.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
