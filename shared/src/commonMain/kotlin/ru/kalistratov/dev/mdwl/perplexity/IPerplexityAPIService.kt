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
     * @param systemPromptLabel Дополнительная роль для системного промпта (например, Senior Kotlin developer)
     * @return Ответ от AI модели или null в случае ошибки
     * 
     * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
     */
    suspend fun getResponse(
        message: String,
        systemPromptLabel: String? = null
    ): String?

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
     * Закрывает HTTP клиент и освобождает ресурсы.
     * Должен вызываться при завершении работы приложения.
     */
    suspend fun close()
}
