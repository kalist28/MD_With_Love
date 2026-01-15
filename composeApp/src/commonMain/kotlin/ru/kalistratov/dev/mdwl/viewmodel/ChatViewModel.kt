package ru.kalistratov.dev.mdwl.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import ru.kalistratov.dev.mdwl.config.PerplexityConfig
import ru.kalistratov.dev.mdwl.config.ResponseMode
import ru.kalistratov.dev.mdwl.perplexity.IPerplexityAPIService
import ru.kalistratov.dev.mdwl.perplexity.InteractiveQuestionResponse
import ru.kalistratov.dev.mdwl.perplexity.MessageHistoryItem
import ru.kalistratov.dev.mdwl.perplexity.PerplexityResponse
import ru.kalistratov.dev.mdwl.perplexity.PerplexityStreamEvent
import ru.kalistratov.dev.mdwl.perplexity.PerplexityStreamMetadata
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
    val selectedOption: QuestionOption? = null,
    val streamMetadata: PerplexityStreamMetadata? = null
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
        startStreamingResponse(
            messageText = messageText,
            history = history,
            previousMessages = updatedMessages,
            inputText = ""
        )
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
        
        // Формируем историю из обновленных сообщений (включая выбранный вариант)
        val history = buildMessageHistory(updatedMessages)
        
        // Отправляем только выбранный вариант как текст сообщения
        val selectedText = "Выбранный ответ: ${option.text}"
        
        // Отправляем запрос к Perplexity API с историей
        startStreamingResponse(
            messageText = selectedText,
            history = history,
            previousMessages = updatedMessages,
            inputText = null
        )
    }

    private fun startStreamingResponse(
        messageText: String,
        history: List<MessageHistoryItem>,
        previousMessages: List<ChatMessage>,
        inputText: String?
    ) {
        val responseMode = PerplexityConfig.responseMode
        val aiMessageId = generateMessageId()
        val aiMessage = ChatMessage(
            id = aiMessageId,
            text = "",
            isUser = false
        )

        val messagesWithPlaceholder = previousMessages + aiMessage
        val updatedInput = inputText ?: _uiState.value.inputText

        _uiState.value = _uiState.value.copy(
            messages = messagesWithPlaceholder,
            inputText = updatedInput,
            isLoading = true,
            error = null
        )

        viewModelScope.launch {
            val responseBuilder = StringBuilder()
            var streamMetadata: PerplexityStreamMetadata? = null

            try {
                perplexityService.streamResponseWithHistory(messageText, history)
                    .flowOn(Dispatchers.IO)
                    .collect { event ->
                    when (event) {
                        is PerplexityStreamEvent.ContentChunk -> {
                            responseBuilder.append(event.content)
                            if (responseMode == ResponseMode.DIALOG) {
                                updateMessageById(aiMessageId) { message ->
                                    message.copy(text = responseBuilder.toString())
                                }
                            }
                        }
                        is PerplexityStreamEvent.Metadata -> {
                            streamMetadata = event.metadata
                        }
                        PerplexityStreamEvent.Done -> {
                            finalizeStreamingMessage(
                                messageId = aiMessageId,
                                responseText = responseBuilder.toString(),
                                metadata = streamMetadata
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                setError("Ошибка: ${e.message ?: "Неизвестная ошибка"}")
            }
        }
    }

    private fun finalizeStreamingMessage(
        messageId: String,
        responseText: String,
        metadata: PerplexityStreamMetadata?
    ) {
        val responseMode = PerplexityConfig.responseMode
        val isJsonMode = responseMode == ResponseMode.JSON

        val interactiveQuestion = if (isJsonMode) {
            parseInteractiveQuestion(responseText)
        } else {
            null
        }
        val parsedResponse = if (isJsonMode && interactiveQuestion == null) {
            perplexityService.parseResponse(responseText)
        } else {
            null
        }

        val answerText = if (isJsonMode) {
            parsedResponse?.answer?.trim().orEmpty()
        } else {
            responseText.trim()
        }

        if (isJsonMode && interactiveQuestion == null && parsedResponse == null) {
            setError("Не удалось разобрать ответ. Проверьте формат JSON.")
            return
        }

        if (isJsonMode && interactiveQuestion == null && answerText.isEmpty()) {
            setError("Ответ пустой. Проверьте формат JSON.")
            return
        }

        updateMessageById(messageId) { message ->
            message.copy(
                text = answerText,
                interactiveQuestion = interactiveQuestion,
                perplexityResponse = parsedResponse,
                streamMetadata = metadata
            )
        }

        _uiState.value = _uiState.value.copy(isLoading = false)
    }

    private fun updateMessageById(
        messageId: String,
        update: (ChatMessage) -> ChatMessage
    ) {
        val currentMessages = _uiState.value.messages
        val messageIndex = currentMessages.indexOfFirst { it.id == messageId }
        if (messageIndex == -1) return

        val updatedMessages = currentMessages.toMutableList().apply {
            set(messageIndex, update(currentMessages[messageIndex]))
        }

        _uiState.value = _uiState.value.copy(messages = updatedMessages)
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

    private fun setError(message: String) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            error = message
        )
    }

    /**
     * Генерирует уникальный ID для сообщения
     */
    private fun generateMessageId(): String {
        return "msg_${System.currentTimeMillis()}_${(0..9999).random()}"
    }
}
