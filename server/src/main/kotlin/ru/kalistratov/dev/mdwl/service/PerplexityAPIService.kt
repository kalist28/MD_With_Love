package ru.kalistratov.dev.mdwl.service

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.kalistratov.dev.mdwl.config.BotConfig

/**
 * Сервис для взаимодействия с Perplexity API.
 * 
 * Perplexity предоставляет OpenAI-совместимый API с веб-поиском и обоснованными ответами.
 * Используется для генерации ответов на основе пользовательских сообщений с использованием
 * актуальной информации из интернета.
 * 
 * @see <a href="https://docs.perplexity.ai/getting-started/overview">Perplexity API - Overview</a>
 * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
 */
class PerplexityAPIService {
    /**
     * HTTP клиент для запросов к Perplexity API.
     * Настроен с JSON сериализацией и базовым URL.
     * 
     * Документация Ktor Client: https://ktor.io/docs/client.html
     */
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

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
    suspend fun getResponse(message: String): String? = withContext(Dispatchers.IO) {
        try {
            // Формируем запрос в формате OpenAI-совместимого API
            // Документация: https://docs.perplexity.ai/grounded-llm/chat-completions-sdk
            val request = ChatCompletionRequest(
                model = BotConfig.perplexityModel,
                messages = listOf(
                    ChatMessage(
                        role = "user",
                        content = message
                    )
                )
            )

            // Отправляем POST запрос к Perplexity API
            // Base URL: https://api.perplexity.ai
            // Endpoint: /chat/completions
            // Аутентификация через заголовок Authorization: Bearer <API_KEY>
            // Документация: https://docs.perplexity.ai/getting-started/overview
            val httpResponse = client.post("${BotConfig.PERPLEXITY_BASE_URL}/chat/completions") {
                header(HttpHeaders.Authorization, "Bearer ${BotConfig.perplexityApiKey}")
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            // Проверяем статус ответа
            if (!httpResponse.status.isSuccess()) {
                // Если статус не успешный, пытаемся прочитать ошибку
                val errorBody = httpResponse.bodyAsText()
                println("Ошибка Perplexity API (${httpResponse.status}): $errorBody")
                
                // Пытаемся десериализовать ошибку
                try {
                    val errorResponse = Json.decodeFromString<PerplexityErrorResponse>(errorBody)
                    val errorMessage = errorResponse.error?.message ?: errorResponse.message ?: errorBody
                    println("Ошибка Perplexity API: $errorMessage")
                } catch (e: Exception) {
                    // Если не удалось десериализовать, просто выводим тело ответа
                    println("Ошибка Perplexity API (не удалось десериализовать): $errorBody")
                }
                
                return@withContext null
            }

            // Десериализуем успешный ответ
            val response: ChatCompletionResponse = httpResponse.body()

            // Извлекаем текст ответа из первого выбора
            // Проверяем наличие choices перед доступом
            if (response.choices.isNullOrEmpty()) {
                println("Ответ от Perplexity API не содержит choices. Полный ответ: ${httpResponse.bodyAsText()}")
                return@withContext null
            }
            
            response.choices.firstOrNull()?.message?.content
        } catch (e: kotlinx.serialization.SerializationException) {
            // Ошибка десериализации - возможно, API вернул ошибку
            println("Ошибка десериализации ответа от Perplexity API: ${e.message}")
            e.printStackTrace()
            null
        } catch (e: Exception) {
            // Логируем ошибку для отладки
            println("Ошибка при запросе к Perplexity API: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    /**
     * Закрывает HTTP клиент и освобождает ресурсы.
     * Должен вызываться при завершении работы приложения.
     */
    suspend fun close() {
        client.close()
    }
}

/**
 * Запрос для chat completions в формате OpenAI.
 * 
 * Perplexity использует OpenAI-совместимый формат запросов.
 * 
 * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
 * @see <a href="https://docs.perplexity.ai/grounded-llm/openai-compatibility">Perplexity API - OpenAI Compatibility</a>
 */
@Serializable
private data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>
)

/**
 * Сообщение в формате OpenAI.
 */
@Serializable
private data class ChatMessage(
    val role: String,
    val content: String
)

/**
 * Ответ от Perplexity API в формате OpenAI.
 * 
 * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
 */
@Serializable
private data class ChatCompletionResponse(
    val choices: List<Choice>? = null,
    val id: String? = null,
    val model: String? = null,
    val created: Long? = null
)

/**
 * Вариант ответа от AI модели.
 */
@Serializable
private data class Choice(
    val message: ChatMessage
)

/**
 * Структура ошибки от Perplexity API.
 * 
 * Используется для обработки ошибок API.
 * Perplexity может возвращать ошибки в разных форматах.
 */
@Serializable
private data class PerplexityErrorResponse(
    val error: PerplexityError? = null,
    val message: String? = null
)

/**
 * Информация об ошибке от Perplexity API.
 */
@Serializable
private data class PerplexityError(
    val message: String? = null,
    val type: String? = null,
    val code: Int? = null,
    val param: String? = null
)
