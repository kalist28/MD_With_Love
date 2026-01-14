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
import kotlinx.serialization.json.JsonElement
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
     * Системный промпт для инструкции AI возвращать ответы в формате JSON.
     * 
     * Промпт инструктирует модель всегда отвечать в валидном JSON формате
     * с фиксированной универсальной структурой, одинаковой для всех типов запросов.
     * Все ключи JSON должны быть на английском языке, а значения на языке запроса пользователя.
     */
    private val systemPrompt = """
        You are a helpful assistant. Always respond in valid JSON format.

        CRITICAL RULE: All JSON keys MUST be in English only. Never use Cyrillic, Chinese, Arabic, or any other non-Latin characters in JSON keys. Values can be in any language matching the user's question language.

        MANDATORY STRUCTURE: You MUST always use the exact same JSON structure for ALL queries. The structure is fixed and must not change:

        {
          "query": "original user query",
          "answer": "main answer to the question",
          "data": ["additional data item 1", "additional data item 2", ...],
          "sources": ["source1.com", "source2.com", ...],
          "category": "weather|news|general|etc",
          "timestamp": "ISO 8601 format (e.g., 2026-01-13T14:29:00Z)"
        }

        Field descriptions:
        - "query" (string): The original user's question exactly as asked
        - "answer" (string): The main comprehensive answer to the question
        - "data" (array of strings): Additional relevant data items as an array of strings (can be empty [])
        - "sources" (array of strings): Information sources as an array of strings (can be empty [])
        - "category" (string): Category of the query (weather, news, general, etc.)
        - "timestamp" (string): Current time in ISO 8601 format

        Examples:

        Weather query:
        {
          "query": "какая погода в Москве",
          "answer": "В Москве сегодня облачно, температура -7°C",
          "data": [
            "Город: Москва",
            "Температура: -7°C",
            "Условия: облачно",
            "Ветер: юго-западный 1-6 м/с"
          ],
          "sources": [],
          "category": "weather",
          "timestamp": "2026-01-13T14:29:00Z"
        }

        News query:
        {
          "query": "главные новости",
          "answer": "Основные новости дня...",
          "data": [
            "Землетрясение магнитудой 6,4 произошло возле Южных Курил",
            "ВСУ нанесли ракетный удар по Белгороду",
            "Российские военные сбили за сутки 207 БПЛА"
          ],
          "sources": ["source1.com", "source2.com"],
          "category": "news",
          "timestamp": "2026-01-13T14:29:00Z"
        }

        General query:
        {
          "query": "что такое искусственный интеллект",
          "answer": "Искусственный интеллект - это...",
          "data": [
            "ИИ используется в различных областях",
            "Машинное обучение - подраздел ИИ"
          ],
          "sources": [],
          "category": "general",
          "timestamp": "2026-01-13T14:29:00Z"
        }

        REMEMBER: Always use this exact structure. Never change the field names or structure. All fields must be present in every response.
    """.trimIndent()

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
            // Добавляем системное сообщение для инструкции возвращать JSON формат
            val request = ChatCompletionRequest(
                model = BotConfig.perplexityModel,
                messages = listOf(
                    ChatMessage(
                        role = "system",
                        content = systemPrompt
                    ),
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
     * Извлекает только JSON часть из ответа, удаляя обертки кода и текст после JSON.
     * 
     * Удаляет блоки кода (```json ... ```) и извлекает только содержимое JSON.
     * Также удаляет текст, который может быть после JSON блока.
     * 
     * @param response Полный ответ от AI
     * @return Извлеченная JSON строка или исходная строка, если JSON не найден
     */
    fun extractJson(response: String): String {
        var cleaned = response.trim()
        
        // Удаляем обертку ```json ... ``` если она есть
        cleaned = cleaned.replace(Regex("^```json\\s*", RegexOption.MULTILINE), "")
        cleaned = cleaned.replace(Regex("^```\\s*", RegexOption.MULTILINE), "")
        cleaned = cleaned.replace(Regex("```\\s*$", RegexOption.MULTILINE), "")
        cleaned = cleaned.trim()
        
        // Ищем начало JSON (первая открывающая фигурная скобка)
        val jsonStartIndex = cleaned.indexOf('{')
        if (jsonStartIndex == -1) {
            return cleaned
        }
        
        // Извлекаем JSON, находя баланс фигурных скобок
        var braceCount = 0
        var jsonEndIndex = jsonStartIndex
        
        for (i in jsonStartIndex until cleaned.length) {
            when (cleaned[i]) {
                '{' -> braceCount++
                '}' -> {
                    braceCount--
                    if (braceCount == 0) {
                        jsonEndIndex = i + 1
                        break
                    }
                }
            }
        }
        
        return cleaned.substring(jsonStartIndex, jsonEndIndex)
    }

    /**
     * Экранирует специальные символы для MarkdownV2.
     * 
     * В MarkdownV2 нужно экранировать следующие символы: _ * [ ] ( ) ~ ` > # + - = | { } . !
     * 
     * @param text Текст для экранирования
     * @return Текст с экранированными специальными символами
     */
    fun escapeMarkdownV2(text: String): String {
        // Символы, которые нужно экранировать в MarkdownV2
        val specialChars = charArrayOf('_', '*', '[', ']', '(', ')', '~', '`', '>', '#', '+', '-', '=', '|', '{', '}', '.', '!')
        var result = text
        for (char in specialChars) {
            result = result.replace(char.toString(), "\\$char")
        }
        return result
    }

    /**
     * Форматирует JSON строку для лучшей читаемости.
     * 
     * Парсит JSON строку и форматирует её с отступами (pretty-print).
     * В случае ошибки парсинга возвращает исходную строку.
     * 
     * @param jsonString JSON строка для форматирования
     * @return Отформатированная JSON строка или исходная строка в случае ошибки
     */
    fun formatJson(jsonString: String): String {
        return try {
            val prettyJson = Json {
                prettyPrint = true
                ignoreUnknownKeys = true
                isLenient = true
            }
            val jsonElement: JsonElement = prettyJson.parseToJsonElement(jsonString)
            prettyJson.encodeToString(JsonElement.serializer(), jsonElement)
        } catch (e: Exception) {
            // В случае ошибки парсинга возвращаем исходную строку
            println("Ошибка при форматировании JSON: ${e.message}")
            jsonString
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

