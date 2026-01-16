package ru.kalistratov.dev.mdwl.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ru.kalistratov.dev.mdwl.config.ResponseMode
import ru.kalistratov.dev.mdwl.config.SystemPromptMode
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
    var currentResponseMode by remember { mutableStateOf(ResponseMode.JSON) }
    var currentSystemPromptMode by remember { mutableStateOf(SystemPromptMode.DEFAULT) }
    var currentExpertsEnabled by remember { mutableStateOf(false) }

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

        currentResponseMode = try {
            ru.kalistratov.dev.mdwl.config.PerplexityConfig.responseMode
        } catch (e: Exception) {
            ResponseMode.JSON
        }

        currentSystemPromptMode = try {
            ru.kalistratov.dev.mdwl.config.PerplexityConfig.systemPromptMode
        } catch (e: Exception) {
            SystemPromptMode.DEFAULT
        }

        currentExpertsEnabled = try {
            ru.kalistratov.dev.mdwl.config.PerplexityConfig.expertsEnabled
        } catch (e: Exception) {
            false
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
                    currentResponseMode = currentResponseMode,
                    onResponseModeChange = { mode ->
                        currentResponseMode = mode
                        try {
                            ru.kalistratov.dev.mdwl.config.PerplexityConfig.setResponseMode(mode)
                        } catch (e: Exception) {
                            // Игнорируем ошибки на iOS или если метод не доступен
                        }
                    },
                    currentSystemPromptMode = currentSystemPromptMode,
                    onSystemPromptModeChange = { mode ->
                        currentSystemPromptMode = mode
                        try {
                            ru.kalistratov.dev.mdwl.config.PerplexityConfig.setSystemPromptMode(mode)
                        } catch (e: Exception) {
                            // Игнорируем ошибки на iOS или если метод не доступен
                        }
                    },
                    expertsEnabled = currentExpertsEnabled,
                    onExpertsEnabledChange = { enabled ->
                        currentExpertsEnabled = enabled
                        try {
                            ru.kalistratov.dev.mdwl.config.PerplexityConfig.setExpertsEnabled(enabled)
                        } catch (e: Exception) {
                            // Игнорируем ошибки на iOS или если метод не доступен
                        }
                    },
                    onBack = { showSettings = false },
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
