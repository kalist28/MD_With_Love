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
import ru.kalistratov.dev.mdwl.perplexity.InteractiveQuestionResponse
import ru.kalistratov.dev.mdwl.perplexity.MessageHistoryItem
import ru.kalistratov.dev.mdwl.perplexity.PerplexityResponse
import ru.kalistratov.dev.mdwl.perplexity.QuestionOption

/**
 * Модель данных для сообщения в чате
 */
data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val perplexityResponse: PerplexityResponse? = null,
    val interactiveQuestion: InteractiveQuestionResponse? = null,
    val selectedOption: QuestionOption? = null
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
        
        sendMessageInternal(currentText)
    }

    /**
     * Внутренний метод для отправки сообщения с поддержкой истории
     */
    private fun sendMessageInternal(messageText: String) {
        // Сохраняем старые сообщения ДО обновления состояния
        val previousMessages = _uiState.value.messages
        
        // Добавляем сообщение пользователя
        val userMessage = ChatMessage(
            id = generateMessageId(),
            text = messageText,
            isUser = true
        )
        
        val updatedMessages = previousMessages + userMessage
        _uiState.value = _uiState.value.copy(
            messages = updatedMessages,
            inputText = "",
            isLoading = true,
            error = null
        )
        
        // Формируем историю сообщений для API из предыдущих сообщений (без текущего)
        // Текущее сообщение будет добавлено в API отдельно
        val history = buildMessageHistory(previousMessages)
        
        // Отладочная информация
        println("Отправка сообщения: '$messageText'")
        println("Предыдущих сообщений: ${previousMessages.size}")
        println("История для API: ${history.size} элементов")
        history.forEachIndexed { index, item ->
            println("  [$index] ${item.role}: ${item.content.take(50)}")
        }
        
        // Отправляем запрос к Perplexity API с историей
        viewModelScope.launch {
            try {
                val response = perplexityService.getResponseWithHistory(messageText, history)
                
                if (response != null) {
                    processApiResponse(response, updatedMessages)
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
     * Обрабатывает выбор варианта ответа на интерактивный вопрос
     */
    fun selectQuestionOption(messageId: String, option: QuestionOption) {
        val currentMessages = _uiState.value.messages
        val messageIndex = currentMessages.indexOfFirst { it.id == messageId }
        
        if (messageIndex == -1 || currentMessages[messageIndex].interactiveQuestion == null) {
            return
        }
        
        // Обновляем сообщение с выбранным вариантом
        val updatedMessage = currentMessages[messageIndex].copy(selectedOption = option)
        val updatedMessages = currentMessages.toMutableList().apply {
            set(messageIndex, updatedMessage)
        }
        
        _uiState.value = _uiState.value.copy(
            messages = updatedMessages,
            isLoading = true,
            error = null
        )
        
        // Формируем историю из обновленных сообщений (включая выбранный вариант)
        val history = buildMessageHistory(updatedMessages)
        
        // Отправляем только выбранный вариант как текст сообщения
        val selectedText = "Выбранный ответ: ${option.text}"
        
        // Отправляем запрос к Perplexity API с историей
        viewModelScope.launch {
            try {
                val response = perplexityService.getResponseWithHistory(selectedText, history)
                
                if (response != null) {
                    processApiResponse(response, updatedMessages)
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
     * Обрабатывает ответ от API и добавляет соответствующее сообщение
     */
    private fun processApiResponse(response: String, previousMessages: List<ChatMessage>) {
        // Пытаемся распарсить как интерактивный вопрос
        val interactiveQuestion = parseInteractiveQuestion(response)
        
        if (interactiveQuestion != null) {
            // Это интерактивный вопрос
            val aiMessage = ChatMessage(
                id = generateMessageId(),
                text = response,
                isUser = false,
                interactiveQuestion = interactiveQuestion
            )
            
            _uiState.value = _uiState.value.copy(
                messages = previousMessages + aiMessage,
                isLoading = false
            )
        } else {
            // Пытаемся распарсить как обычный ответ
            val parsedResponse = perplexityService.parseResponse(response)
            
            val aiMessage = ChatMessage(
                id = generateMessageId(),
                text = response,
                isUser = false,
                perplexityResponse = parsedResponse
            )
            
            _uiState.value = _uiState.value.copy(
                messages = previousMessages + aiMessage,
                isLoading = false
            )
        }
    }

    /**
     * Парсит ответ как интерактивный вопрос
     */
    private fun parseInteractiveQuestion(response: String): InteractiveQuestionResponse? {
        return perplexityService.parseInteractiveQuestion(response)
    }

    /**
     * Строит историю сообщений для передачи в API
     */
    private fun buildMessageHistory(messages: List<ChatMessage>): List<MessageHistoryItem> {
        val history = mutableListOf<MessageHistoryItem>()
        
        messages.forEach { message ->
            when {
                message.isUser -> {
                    // Сообщение пользователя
                    history.add(MessageHistoryItem(role = "user", content = message.text))
                }
                message.interactiveQuestion != null && message.selectedOption == null -> {
                    // Интерактивный вопрос от AI (только если вариант еще не выбран)
                    val questionText = message.interactiveQuestion.question
                    val optionsText = message.interactiveQuestion.options.joinToString(", ") { it.text }
                    history.add(
                        MessageHistoryItem(
                            role = "assistant",
                            content = "$questionText\nВарианты: $optionsText"
                        )
                    )
                }
                message.interactiveQuestion != null && message.selectedOption != null -> {
                    // Интерактивный вопрос с выбранным вариантом
                    // Добавляем только вопрос как assistant, выбранный вариант будет добавлен отдельно в API
                    val questionText = message.interactiveQuestion.question
                    val optionsText = message.interactiveQuestion.options.joinToString(", ") { it.text }
                    history.add(
                        MessageHistoryItem(
                            role = "assistant",
                            content = "$questionText\nВарианты: $optionsText"
                        )
                    )
                    // Выбранный вариант НЕ добавляем здесь, он будет добавлен как текущее сообщение в getResponseWithHistory
                }
                message.perplexityResponse != null -> {
                    // Обычный ответ от AI
                    history.add(MessageHistoryItem(role = "assistant", content = message.perplexityResponse.answer))
                }
                !message.isUser -> {
                    // Обычный текстовый ответ от AI (только если нет других полей)
                    if (message.interactiveQuestion == null && message.perplexityResponse == null) {
                        history.add(MessageHistoryItem(role = "assistant", content = message.text))
                    }
                }
            }
        }
        
        return history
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
