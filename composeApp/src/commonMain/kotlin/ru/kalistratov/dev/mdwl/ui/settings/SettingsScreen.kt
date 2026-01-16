package ru.kalistratov.dev.mdwl.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ru.kalistratov.dev.mdwl.config.ResponseMode
import ru.kalistratov.dev.mdwl.config.SystemPromptMode

/**
 * Экран настроек для ввода API ключа
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentApiKey: String,
    onApiKeyChange: (String) -> Unit,
    currentResponseMode: ResponseMode,
    onResponseModeChange: (ResponseMode) -> Unit,
    currentSystemPromptMode: SystemPromptMode,
    onSystemPromptModeChange: (SystemPromptMode) -> Unit,
    expertsEnabled: Boolean,
    onExpertsEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var apiKey by remember { mutableStateOf(currentApiKey) }
    var responseMode by remember { mutableStateOf(currentResponseMode) }
    var systemPromptMode by remember { mutableStateOf(currentSystemPromptMode) }
    var expertsModeEnabled by remember { mutableStateOf(expertsEnabled) }
    val isSimplePromptWithJson = systemPromptMode == SystemPromptMode.SIMPLE &&
        responseMode == ResponseMode.JSON

    Column {
        TopAppBar(
            title = { Text("Настройки") },
            navigationIcon = {
                TextButton(onClick = onBack) {
                    Text("Назад")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        )

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {


            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Perplexity API Key",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Введите ваш API ключ от Perplexity. Получить ключ можно на https://www.perplexity.ai",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        placeholder = { Text("pplx-...") },
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            if (apiKey.isNotBlank()) {
                                onApiKeyChange(apiKey)
                            }
                            val resolvedResponseMode = if (isSimplePromptWithJson) {
                                ResponseMode.DIALOG
                            } else {
                                responseMode
                            }
                            onResponseModeChange(resolvedResponseMode)
                            onSystemPromptModeChange(systemPromptMode)
                            onExpertsEnabledChange(expertsModeEnabled)
                            onSave()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = apiKey.isNotBlank() ||
                                responseMode != currentResponseMode ||
                                systemPromptMode != currentSystemPromptMode ||
                                expertsModeEnabled != expertsEnabled
                    ) {
                        Text("Сохранить")
                    }
                }
            }

            if (isSimplePromptWithJson) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = "В режиме \"Простой\" JSON-ответы могут быть невалидны. " +
                                "При сохранении будет выбран режим \"Диалог\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Режим ответов",
                        style = MaterialTheme.typography.titleSmall
                    )
                    ResponseModeOption(
                        mode = ResponseMode.JSON,
                        selectedMode = responseMode,
                        onSelect = {
                            responseMode = it
                            onResponseModeChange(it)
                        }
                    )
                    ResponseModeOption(
                        mode = ResponseMode.DIALOG,
                        selectedMode = responseMode,
                        onSelect = {
                            responseMode = it
                            onResponseModeChange(it)
                        }
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Системный промпт",
                        style = MaterialTheme.typography.titleSmall
                    )
                    SystemPromptModeOption(
                        mode = SystemPromptMode.DEFAULT,
                        selectedMode = systemPromptMode,
                        onSelect = {
                            systemPromptMode = it
                            onSystemPromptModeChange(it)
                        }
                    )
                    SystemPromptModeOption(
                        mode = SystemPromptMode.SIMPLE,
                        selectedMode = systemPromptMode,
                        onSelect = {
                            systemPromptMode = it
                            onSystemPromptModeChange(it)
                        }
                    )
                    SystemPromptModeOption(
                        mode = SystemPromptMode.STEP_BY_STEP,
                        selectedMode = systemPromptMode,
                        onSelect = {
                            systemPromptMode = it
                            onSystemPromptModeChange(it)
                        }
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Группа экспертов",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Каждый эксперт дает отдельное решение задачи",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = expertsModeEnabled,
                        onCheckedChange = {
                            expertsModeEnabled = it
                            onExpertsEnabledChange(it)
                        }
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Как получить API ключ:",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "1. Зарегистрируйтесь на perplexity.ai\n" +
                                "2. Перейдите в раздел API\n" +
                                "3. Создайте новый API ключ\n" +
                                "4. Скопируйте ключ и вставьте выше",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ResponseModeOption(
    mode: ResponseMode,
    selectedMode: ResponseMode,
    onSelect: (ResponseMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when (mode) {
        ResponseMode.JSON -> "JSON (структурированный ответ)"
        ResponseMode.DIALOG -> "Диалог (уточняющие вопросы)"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = mode == selectedMode,
            onClick = { onSelect(mode) }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun SystemPromptModeOption(
    mode: SystemPromptMode,
    selectedMode: SystemPromptMode,
    onSelect: (SystemPromptMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when (mode) {
        SystemPromptMode.DEFAULT -> "Стандартный"
        SystemPromptMode.SIMPLE -> "Простой (пустой промпт)"
        SystemPromptMode.STEP_BY_STEP -> "Пошаговый"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = mode == selectedMode,
            onClick = { onSelect(mode) }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
