package ru.kalistratov.dev.mdwl.perplexity

/**
 * Интерфейс для взаимодействия с Perplexity API.
 * 
 * Perplexity предоставляет OpenAI-совместимый API с веб-поиском и обоснованными ответами.
 * Используется для генерации ответов на основе пользовательских сообщений с использованием
 * актуальной информации из интернета.
 * 
 * @see <a href="https://docs.perplexity.ai/getting-started/overview">Perplexity API - Overview</a>
 * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
 */
interface IPerplexityAPIService {
    /**
     * Отправляет сообщение в Perplexity API и получает ответ.
     * 
     * Использует OpenAI-совместимый формат запросов через endpoint /chat/completions.
     * Perplexity автоматически выполняет веб-поиск для получения актуальной информации.
     * 
     * @param message Текст сообщения от пользователя
     * @return Ответ от AI модели или null в случае ошибки
     * 
     * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
     */
    suspend fun getResponse(message: String): String?

    /**
     * Отправляет сообщение в Perplexity API с историей диалога и получает ответ.
     * 
     * Использует OpenAI-совместимый формат запросов через endpoint /chat/completions.
     * Передает всю историю диалога для поддержания контекста.
     * 
     * @param message Текст текущего сообщения от пользователя
     * @param history История предыдущих сообщений в диалоге
     * @return Ответ от AI модели или null в случае ошибки
     * 
     * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
     */
    suspend fun getResponseWithHistory(message: String, history: List<MessageHistoryItem>): String?

    /**
     * Потоковый ответ от Perplexity API с историей диалога.
     *
     * Возвращает поток событий, где контент приходит чанками,
     * а metadata может появиться только в финальных чанках.
     *
     * @param message Текст текущего сообщения от пользователя
     * @param history История предыдущих сообщений в диалоге
     * @return Поток событий PerplexityStreamEvent
     *
     * @see <a href="https://docs.perplexity.ai/guides/streaming-responses">Perplexity API - Streaming Responses</a>
     */
    fun streamResponseWithHistory(
        message: String,
        history: List<MessageHistoryItem>
    ): kotlinx.coroutines.flow.Flow<PerplexityStreamEvent>

    /**
     * Извлекает только JSON часть из ответа, удаляя обертки кода и текст после JSON.
     * 
     * @param response Полный ответ от AI
     * @return Извлеченная JSON строка или исходная строка, если JSON не найден
     */
    fun extractJson(response: String): String

    /**
     * Парсит JSON строку в объект PerplexityResponse.
     * 
     * Извлекает JSON из ответа, удаляя обертки кода, и десериализует в структурированный объект.
     * В случае ошибки парсинга возвращает null.
     * 
     * @param response Полный ответ от AI или JSON строка
     * @return Объект PerplexityResponse или null в случае ошибки парсинга
     */
    fun parseResponse(response: String): PerplexityResponse?

    /**
     * Парсит JSON строку в объект InteractiveQuestionResponse.
     * 
     * Извлекает JSON из ответа, удаляя обертки кода, и десериализует в структурированный объект.
     * В случае ошибки парсинга возвращает null.
     * 
     * @param response Полный ответ от AI или JSON строка
     * @return Объект InteractiveQuestionResponse или null в случае ошибки парсинга
     */
    fun parseInteractiveQuestion(response: String): InteractiveQuestionResponse?

    /**
     * Закрывает HTTP клиент и освобождает ресурсы.
     * Должен вызываться при завершении работы приложения.
     */
    suspend fun close()
}
