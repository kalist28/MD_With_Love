package ru.kalistratov.dev.mdwl.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.kalistratov.dev.mdwl.ui.components.InputField
import ru.kalistratov.dev.mdwl.ui.components.LoadingIndicator
import ru.kalistratov.dev.mdwl.ui.components.MessageBubble
import ru.kalistratov.dev.mdwl.viewmodel.ChatViewModel

/**
 * Экран чата с AI
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    
    // Автоматическая прокрутка к последнему сообщению
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            coroutineScope.launch {
                listState.animateScrollToItem(uiState.messages.size - 1)
            }
        }
    }
    
    // Показываем ошибку, если она есть
    uiState.error?.let { error ->
        LaunchedEffect(error) {
            // Можно показать Snackbar или другой способ отображения ошибки
        }
    }
    
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Заголовок
        TopAppBar(
            title = { Text("AI Чат") },
            actions = {
                TextButton(onClick = onSettingsClick) {
                    Text("Настройки")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        )

        Text(
            text = "Текущий промпт: ${uiState.currentSystemPromptLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
        
        // Список сообщений
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(uiState.messages) { message ->
                MessageBubble(message = message)
            }
            
            // Индикатор загрузки
            if (uiState.isLoading) {
                item {
                    LoadingIndicator()
                }
            }
        }
        
        // Поле ввода
        InputField(
            text = uiState.inputText,
            onTextChange = viewModel::updateInputText,
            onSendClick = viewModel::sendMessage,
            enabled = !uiState.isLoading
        )
        
        // Отображение ошибки
        uiState.error?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::clearError) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }
}
