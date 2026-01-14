package ru.kalistratov.dev.mdwl.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.kalistratov.dev.mdwl.perplexity.IPerplexityAPIService
import ru.kalistratov.dev.mdwl.perplexity.PerplexityResponse

/**
 * Модель данных для сообщения в чате
 */
data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val perplexityResponse: PerplexityResponse? = null
)

/**
 * Состояние UI чата
 */
data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val inputText: String = ""
)

/**
 * ViewModel для управления состоянием чата
 */
class ChatViewModel(
    private val perplexityService: IPerplexityAPIService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) {
    private val viewModelScope = CoroutineScope(SupervisorJob() + dispatcher)
    
    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()
    
    /**
     * Обновляет текст в поле ввода
     */
    fun updateInputText(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text, error = null)
    }
    
    /**
     * Отправляет сообщение пользователя и получает ответ от AI
     */
    fun sendMessage() {
        val currentText = _uiState.value.inputText.trim()
        if (currentText.isEmpty() || _uiState.value.isLoading) return
        
        // Добавляем сообщение пользователя
        val userMessage = ChatMessage(
            id = generateMessageId(),
            text = currentText,
            isUser = true
        )
        
        val updatedMessages = _uiState.value.messages + userMessage
        _uiState.value = _uiState.value.copy(
            messages = updatedMessages,
            inputText = "",
            isLoading = true,
            error = null
        )
        
        // Отправляем запрос к Perplexity API
        viewModelScope.launch {
            try {
                val response = perplexityService.getResponse(currentText)
                
                if (response != null) {
                    // Пытаемся распарсить JSON ответ в структурированный объект
                    val parsedResponse = perplexityService.parseResponse(response)
                    
                    // Добавляем ответ AI с парсированными данными или обычным текстом
                    val aiMessage = ChatMessage(
                        id = generateMessageId(),
                        text = response,
                        isUser = false,
                        perplexityResponse = parsedResponse
                    )
                    
                    _uiState.value = _uiState.value.copy(
                        messages = updatedMessages + aiMessage,
                        isLoading = false
                    )
                } else {
                    // Ошибка получения ответа
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Не удалось получить ответ от AI. Проверьте подключение к интернету и настройки API."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Ошибка: ${e.message ?: "Неизвестная ошибка"}"
                )
            }
        }
    }
    
    /**
     * Очищает ошибку
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    /**
     * Генерирует уникальный ID для сообщения
     */
    private fun generateMessageId(): String {
        return "msg_${System.currentTimeMillis()}_${(0..9999).random()}"
    }
}
