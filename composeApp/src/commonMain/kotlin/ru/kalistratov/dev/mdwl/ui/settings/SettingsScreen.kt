package ru.kalistratov.dev.mdwl.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.kalistratov.dev.mdwl.config.ResponseMode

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
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var apiKey by remember { mutableStateOf(currentApiKey) }
    var responseMode by remember { mutableStateOf(currentResponseMode) }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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
                    placeholder = { Text("pplx-...") },
                    singleLine = true
                )
                
                Button(
                    onClick = {
                        if (apiKey.isNotBlank()) {
                            onApiKeyChange(apiKey)
                        }
                        onResponseModeChange(responseMode)
                        onSave()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = apiKey.isNotBlank() || responseMode != currentResponseMode
                ) {
                    Text("Сохранить")
                }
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
