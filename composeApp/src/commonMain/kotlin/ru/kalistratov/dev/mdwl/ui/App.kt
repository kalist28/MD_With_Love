package ru.kalistratov.dev.mdwl.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ru.kalistratov.dev.mdwl.ui.chat.ChatScreen
import ru.kalistratov.dev.mdwl.ui.settings.SettingsScreen
import ru.kalistratov.dev.mdwl.ui.theme.MdwlTheme
import ru.kalistratov.dev.mdwl.viewmodel.ChatViewModel

/**
 * Главный компонент приложения
 */
@Composable
fun App(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    var showSettings by remember { mutableStateOf(false) }
    var currentApiKey by remember { mutableStateOf("") }
    
    // Пытаемся получить текущий API ключ
    LaunchedEffect(Unit) {
        try {
            // Для получения API ключа нужно использовать expect/actual функцию
            // Пока используем пустую строку, если ключ не установлен
            currentApiKey = try {
                ru.kalistratov.dev.mdwl.config.PerplexityConfig.apiKey
            } catch (e: IllegalStateException) {
                ""
            }
        } catch (e: Exception) {
            currentApiKey = ""
        }
    }
    
    MdwlTheme(darkTheme = isSystemInDarkTheme()) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (showSettings) {
                SettingsScreen(
                    currentApiKey = currentApiKey,
                    onApiKeyChange = { newKey ->
                        currentApiKey = newKey
                        // Сохраняем API ключ
                        try {
                            ru.kalistratov.dev.mdwl.config.PerplexityConfig.setApiKey(newKey)
                        } catch (e: Exception) {
                            // Игнорируем ошибки на iOS или если метод не доступен
                        }
                    },
                    onSave = {
                        showSettings = false
                    }
                )
            } else {
                ChatScreen(
                    viewModel = viewModel,
                    onSettingsClick = { showSettings = true }
                )
            }
        }
    }
}
