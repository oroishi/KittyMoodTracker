package com.example.kittymoodtracker.presentation.settings

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.WindowInsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onSignedOut: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmSignOut by remember { mutableStateOf(false) }

    // Local PIN field state — synced from storage on first load
    var pinInput by rememberSaveable { mutableStateOf("") }
    val savedPin = state.settings.pinCode
    // Initialize pinInput from storage when it changes externally (e.g. on load)
    LaunchedEffect(savedPin) {
        if (pinInput.isEmpty() && savedPin.isNotEmpty()) pinInput = savedPin
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { ev ->
            when (ev) {
                is SettingsEvent.Exported -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        ev.file
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = ev.mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Поделиться")) }
                }
                is SettingsEvent.Message -> {
                    snackbarHostState.showSnackbar(ev.text)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(title = { Text("Настройки") }, windowInsets = WindowInsets(0, 0, 0, 0))
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val s = state.settings

            Section("Тема")
            val options = listOf("Системная", "Светлая", "Тёмная")
            val selectedIndex = when (s.darkTheme) {
                null -> 0
                false -> 1
                true -> 2
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        selected = index == selectedIndex,
                        onClick = {
                            viewModel.setDarkTheme(
                                when (index) { 0 -> null; 1 -> false; else -> true }
                            )
                        }
                    ) { Text(label) }
                }
            }

            Section("Безопасность")
            ToggleRow(
                title = "Блокировка PIN-кодом",
                subtitle = "Запрашивать PIN при открытии приложения",
                checked = s.pinEnabled,
                onChange = { enabled ->
                    viewModel.setPinEnabled(enabled)
                }
            )
            if (s.pinEnabled) {
                val pinError = when {
                    pinInput.isNotEmpty() && pinInput.length < 4 -> "Минимум 4 цифры"
                    else -> null
                }
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { value ->
                        // Only digits, max 8
                        val digits = value.filter { it.isDigit() }.take(8)
                        pinInput = digits
                        if (digits.length in 4..8) viewModel.setPinCode(digits)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("PIN-код (4–8 цифр)") },
                    placeholder = { Text("••••") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = pinError != null,
                    supportingText = {
                        if (pinError != null) Text(pinError, color = MaterialTheme.colorScheme.error)
                        else if (pinInput.length in 4..8) Text("PIN сохранён", color = MaterialTheme.colorScheme.primary)
                    }
                )
            }

            Section("Синхронизация")
            ToggleRow(
                title = "Облачная синхронизация",
                subtitle = "Firebase Firestore (только текстовые данные)",
                checked = s.syncEnabled,
                onChange = viewModel::setSync
            )
            OutlinedButton(
                onClick = { viewModel.runSync() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Синхронизировать сейчас") }

            Section("Экспорт")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.exportMarkdown() }
                ) { Text("Markdown") }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.exportPdf() }
                ) { Text("PDF") }
            }

            Section("Аккаунт")
            OutlinedButton(
                onClick = { confirmSignOut = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Выйти из аккаунта")
            }
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Выйти из аккаунта?") },
            text = { Text("Вы вернётесь к экрану входа.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    viewModel.signOut(onSignedOut)
                }) { Text("Выйти") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val titleColor = if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = titleColor)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
        }
    }
}
