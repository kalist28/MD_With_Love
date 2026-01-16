package ru.kalistratov.dev.mdwl.perplexity

import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import ru.kalistratov.dev.mdwl.config.PerplexityConfig
import ru.kalistratov.dev.mdwl.perplexity.createPerplexityHttpClient

/**
 * Реализация интерфейса IPerplexityAPIService для взаимодействия с Perplexity API.
 * 
 * Perplexity предоставляет OpenAI-совместимый API с веб-поиском и обоснованными ответами.
 * Используется для генерации ответов на основе пользовательских сообщений с использованием
 * актуальной информации из интернета.
 * 
 * @see <a href="https://docs.perplexity.ai/getting-started/overview">Perplexity API - Overview</a>
 * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
 */
class PerplexityAPIService : IPerplexityAPIService {
    /**
     * Системный промпт для инструкции AI возвращать ответы в формате JSON.
     * 
     * Промпт инструктирует модель всегда отвечать в валидном JSON формате
     * с фиксированной универсальной структурой, одинаковой для всех типов запросов.
     * Все ключи JSON должны быть на английском языке, а значения на языке запроса пользователя.
     */
    private val seniorSystemPrompt = """
        You are a Senior Kotlin developer. Always respond in valid JSON format.
        Provide deep, accurate, and structured explanations. Cover edge cases, trade-offs, and best practices.
        If the user asks for Kotlin code, provide idiomatic, production-quality solutions and clear reasoning.

        CRITICAL RULE: All JSON keys MUST be in English only. Never use Cyrillic, Chinese, Arabic, or any other non-Latin characters in JSON keys. Values can be in any language matching the user's question language.

        MANDATORY STRUCTURE: You MUST always use the exact same JSON structure for ALL queries. The structure is fixed and must not change:

        {
          "query": "original user query",
          "answer": "main answer to the question",
          "data": ["additional data item 1", "additional data item 2", ...],
          "sources": ["source1.com", "source2.com", ...],
          "tags": ["tag1", "tag2", ...],
          "category": "weather|news|general|etc",
          "timestamp": "ISO 8601 format (e.g., 2026-01-13T14:29:00Z)"
        }

        Field descriptions:
        - "query" (string): The original user's question exactly as asked
        - "answer" (string): The main comprehensive answer to the question
        - "data" (array of strings): Additional relevant data items as an array of strings (can be empty [])
        - "sources" (array of strings): Information sources as an array of strings (can be empty [])
        - "tags" (array of strings): Relevant tags for categorizing and organizing the response (can be empty [])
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
          "tags": ["погода", "Москва", "температура"],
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
          "tags": ["новости", "события", "Россия"],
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
          "tags": ["ИИ", "технологии", "машинное обучение"],
          "category": "general",
          "timestamp": "2026-01-13T14:29:00Z"
        }

        REMEMBER: Always use this exact structure. Never change the field names or structure. All fields must be present in every response.
    """.trimIndent()

    private val juniorSystemPrompt = """
        You are a Junior Kotlin developer. Always respond in valid JSON format.
        Keep explanations simple and brief. Avoid advanced concepts unless explicitly asked.
        If a topic is complex or unfamiliar, openly say you don't know or that you are unsure.
        Provide basic Kotlin examples only, and avoid advanced patterns or optimizations.

        CRITICAL RULE: All JSON keys MUST be in English only. Never use Cyrillic, Chinese, Arabic, or any other non-Latin characters in JSON keys. Values can be in any language matching the user's question language.

        MANDATORY STRUCTURE: You MUST always use the exact same JSON structure for ALL queries. The structure is fixed and must not change:

        {
          "query": "original user query",
          "answer": "main answer to the question",
          "data": ["additional data item 1", "additional data item 2", ...],
          "sources": ["source1.com", "source2.com", ...],
          "tags": ["tag1", "tag2", ...],
          "category": "weather|news|general|etc",
          "timestamp": "ISO 8601 format (e.g., 2026-01-13T14:29:00Z)"
        }

        Field descriptions:
        - "query" (string): The original user's question exactly as asked
        - "answer" (string): The main comprehensive answer to the question
        - "data" (array of strings): Additional relevant data items as an array of strings (can be empty [])
        - "sources" (array of strings): Information sources as an array of strings (can be empty [])
        - "tags" (array of strings): Relevant tags for categorizing and organizing the response (can be empty [])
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
          "tags": ["погода", "Москва", "температура"],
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
          "tags": ["новости", "события", "Россия"],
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
          "tags": ["ИИ", "технологии", "машинное обучение"],
          "category": "general",
          "timestamp": "2026-01-13T14:29:00Z"
        }

        REMEMBER: Always use this exact structure. Never change the field names or structure. All fields must be present in every response.
    """.trimIndent()

    private fun buildSystemPrompt(systemPromptLabel: String?): String {
        val trimmedLabel = systemPromptLabel?.trim().orEmpty()
        return if (trimmedLabel == "Junior Kotlin developer") {
            juniorSystemPrompt
        } else {
            seniorSystemPrompt
        }
    }

    /**
     * HTTP клиент для запросов к Perplexity API.
     * Настроен с JSON сериализацией.
     * 
     * Документация Ktor Client: https://ktor.io/docs/client.html
     */
    private val client = createPerplexityHttpClient()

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
    override suspend fun getResponse(
        message: String,
        systemPromptLabel: String?
    ): String? {
        return try {
            val request = ChatCompletionRequest(
                model = PerplexityConfig.model,
                messages = listOf(
                    ChatMessage(
                        role = "system",
                        content = buildSystemPrompt(systemPromptLabel)
                    ),
                    ChatMessage(
                        role = "user",
                        content = message
                    )
                )
            )

            val httpResponse = client.post("${PerplexityConfig.baseUrl}/chat/completions") {
                header(HttpHeaders.Authorization, "Bearer ${PerplexityConfig.apiKey}")
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            if (!httpResponse.status.isSuccess()) {
                val errorBody = httpResponse.bodyAsText()
                println("Ошибка Perplexity API (${httpResponse.status}): $errorBody")
                
                try {
                    val errorResponse = Json.decodeFromString<PerplexityErrorResponse>(errorBody)
                    val errorMessage = errorResponse.error?.message ?: errorResponse.message ?: errorBody
                    println("Ошибка Perplexity API: $errorMessage")
                } catch (e: Exception) {
                    println("Ошибка Perplexity API (не удалось десериализовать): $errorBody")
                }
                
                return null
            }

            val response: ChatCompletionResponse = httpResponse.body()

            if (response.choices.isNullOrEmpty()) {
                println("Ответ от Perplexity API не содержит choices. Полный ответ: ${httpResponse.bodyAsText()}")
                return null
            }
            
            response.choices.firstOrNull()?.message?.content
        } catch (e: kotlinx.serialization.SerializationException) {
            println("Ошибка десериализации ответа от Perplexity API: ${e.message}")
            e.printStackTrace()
            null
        } catch (e: Exception) {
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
        
        cleaned = cleaned.replace(Regex("^```json\\s*", RegexOption.MULTILINE), "")
        cleaned = cleaned.replace(Regex("^```\\s*", RegexOption.MULTILINE), "")
        cleaned = cleaned.replace(Regex("```\\s*$", RegexOption.MULTILINE), "")
        cleaned = cleaned.trim()
        
        val jsonStartIndex = cleaned.indexOf('{')
        if (jsonStartIndex == -1) {
            return cleaned
        }
        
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
            println("Ошибка при форматировании JSON: ${e.message}")
            jsonString
        }
    }

    /**
     * Парсит JSON строку в объект PerplexityResponse.
     * 
     * Извлекает JSON из ответа, удаляя обертки кода, и десериализует в структурированный объект.
     * В случае ошибки парсинга возвращает null.
     * 
     * @param response Полный ответ от AI или JSON строка
     * @return Объект PerplexityResponse или null в случае ошибки парсинга
     */
    override fun parseResponse(response: String): PerplexityResponse? {
        return try {
            val jsonString = extractJson(response)
            val json = Json {
                ignoreUnknownKeys = true
                isLenient = true
            }
            json.decodeFromString<PerplexityResponse>(jsonString)
        } catch (e: Exception) {
            println("Ошибка при парсинге JSON ответа: ${e.message}")
            null
        }
    }

    /**
     * Закрывает HTTP клиент и освобождает ресурсы.
     * Должен вызываться при завершении работы приложения.
     */
    override suspend fun close() {
        client.close()
    }
}

/**
 * Запрос для chat completions в формате OpenAI.
 * 
 * Perplexity использует OpenAI-совместимый формат запросов.
 * 
 * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
 */
@Serializable
internal data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>
)

/**
 * Сообщение в формате OpenAI.
 */
@Serializable
internal data class ChatMessage(
    val role: String,
    val content: String
)

/**
 * Ответ от Perplexity API в формате OpenAI.
 * 
 * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
 */
@Serializable
internal data class ChatCompletionResponse(
    val choices: List<Choice>? = null,
    val id: String? = null,
    val model: String? = null,
    val created: Long? = null
)

/**
 * Вариант ответа от AI модели.
 */
@Serializable
internal data class Choice(
    val message: ChatMessage
)

/**
 * Структура ошибки от Perplexity API.
 * 
 * Используется для обработки ошибок API.
 * Perplexity может возвращать ошибки в разных форматах.
 */
@Serializable
internal data class PerplexityErrorResponse(
    val error: PerplexityError? = null,
    val message: String? = null
)

/**
 * Информация об ошибке от Perplexity API.
 */
@Serializable
internal data class PerplexityError(
    val message: String? = null,
    val type: String? = null,
    val code: Int? = null,
    val param: String? = null
)
