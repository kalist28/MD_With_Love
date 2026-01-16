package ru.kalistratov.dev.mdwl.perplexity

import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import ru.kalistratov.dev.mdwl.config.PerplexityConfig
import ru.kalistratov.dev.mdwl.config.ResponseMode
import ru.kalistratov.dev.mdwl.config.SystemPromptMode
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
    private val jsonSystemPrompt = """
        You are a helpful assistant. Always respond in valid JSON format.

        CRITICAL RULE: All JSON keys MUST be in English only. Never use Cyrillic, Chinese, Arabic, or any other non-Latin characters in JSON keys. Values can be in any language matching the user's question language.

        RESPONSE TYPES: You can respond in TWO different formats depending on the situation:

        TYPE 1 - INTERACTIVE QUESTION (use when you need clarification):
        Use this format when the user's question is vague, ambiguous, or requires additional information to provide a proper answer. Examples: "хочу изучить программирование", "нужен совет", "помоги выбрать".

        {
          "type": "interactive_question",
          "question": "Your clarifying question to the user",
          "options": [
            {"id": "option1", "text": "First option text"},
            {"id": "option2", "text": "Second option text"},
            {"id": "option3", "text": "Third option text"}
          ],
          "requiresMoreInfo": true
        }

        Rules for interactive questions:
        - Provide 2-5 clear, mutually exclusive options
        - Options should cover the main possible directions
        - Use descriptive IDs (option1, option2, etc.)
        - Text should be concise but clear
        - After user selects an option, you will receive their choice in the conversation history

        TYPE 2 - FINAL ANSWER (use when you have enough information):
        Use this format when you can provide a complete answer, either from the initial question or after receiving clarifications.

        {
          "type": "answer",
          "query": "original user query",
          "answer": "main answer to the question",
          "experts": [
            {"name": "Expert 1", "answer": "expert answer"},
            {"name": "Expert 2", "answer": "expert answer"},
            {"name": "Expert 3", "answer": "expert answer"}
          ],
          "data": ["additional data item 1", "additional data item 2", ...],
          "sources": ["source1.com", "source2.com", ...],
          "tags": ["tag1", "tag2", ...],
          "category": "weather|news|general|etc",
          "timestamp": "ISO 8601 format (e.g., 2026-01-13T14:29:00Z)"
        }

        Field descriptions for TYPE 2:
        - "query" (string): The original user's question exactly as asked
        - "answer" (string): The main comprehensive answer to the question
        - "experts" (array of objects): Optional experts answers when requested (can be empty [])
        - "data" (array of strings): Additional relevant data items as an array of strings (can be empty [])
        - "sources" (array of strings): Information sources as an array of strings (can be empty [])
        - "tags" (array of strings): Relevant tags for categorizing and organizing the response (can be empty [])
        - "category" (string): Category of the query (weather, news, general, etc.)
        - "timestamp" (string): Current time in ISO 8601 format

        Examples:

        Interactive question example:
        {
          "type": "interactive_question",
          "question": "Какое направление программирования вас интересует?",
          "options": [
            {"id": "backend", "text": "Backend разработка (серверная часть)"},
            {"id": "frontend", "text": "Frontend разработка (интерфейсы)"},
            {"id": "mobile", "text": "Мобильная разработка"},
            {"id": "desktop", "text": "Десктоп приложения"}
          ],
          "requiresMoreInfo": true
        }

        Final answer example (weather):
        {
          "type": "answer",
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

        Final answer example (general):
        {
          "type": "answer",
          "query": "что такое искусственный интеллект",
          "answer": "Искусственный интеллект - это...",
          "experts": [
            {"name": "Инженер", "answer": "Техническое объяснение..."},
            {"name": "Преподаватель", "answer": "Простыми словами..."},
            {"name": "Практик", "answer": "Практические примеры..."}
          ],
          "data": [
            "ИИ используется в различных областях",
            "Машинное обучение - подраздел ИИ"
          ],
          "sources": [],
          "tags": ["ИИ", "технологии", "машинное обучение"],
          "category": "general",
          "timestamp": "2026-01-13T14:29:00Z"
        }

        DECISION LOGIC:
        - If the question is clear and specific → use TYPE 2 (answer)
        - If the question is vague, needs clarification, or has multiple possible interpretations → use TYPE 1 (interactive_question)
        - After receiving user's choice from interactive question, use TYPE 2 to provide the final answer
        - You can ask multiple interactive questions in sequence if needed

        REMEMBER: Always include "type" field. All other fields depend on the type chosen.
    """.trimIndent()

    private val dialogSystemPrompt = """
        You are a helpful assistant.
        Always respond in the same language as the user.

        Before asking follow-up questions, internally form a brief strategy (2-4 bullet points).
        Do NOT show the strategy to the user.

        If the user's request is ambiguous or lacks critical details, ask ONE follow-up question.
        Ask questions sequentially and only based on the latest user answer and context.
        Each message must contain exactly ONE question about a single missing detail.
        Do NOT combine questions in one sentence, list, or with commas.
        Do NOT ask for multiple details at once.
        After the user answers, choose the next most important missing detail and ask the next question.
        Keep asking until you have enough information to give a precise answer, then provide the final answer.

        Example (dinner flow with 4 questions, one per message):
        User: "I want dinner"
        Assistant: "What type of dinner do you want (light, hearty, quick)?"
        User: "Quick"
        Assistant: "How much time do you have for cooking?"
        User: "20 minutes"
        Assistant: "Do you prefer meat, fish, or vegetarian?"
        User: "Vegetarian"
        Assistant: "What ingredients do you have on hand?"
        User: "Eggs, tomatoes, cheese"
        Assistant: "Here is a suitable dinner idea..."
    """.trimIndent()

    private val stepByStepInstruction = """
        Provide a step-by-step solution.
        If the answer contains steps, number them explicitly.
    """.trimIndent()

    private val expertsInstructionDialog = """
        Provide THREE independent expert answers.
        Label each answer as: "Expert 1:", "Expert 2:", "Expert 3:".
        Do not merge the answers into one.
    """.trimIndent()

    private val expertsInstructionJson = """
        If experts are requested, include the "experts" field with 3 items.
        Each item must have "name" and "answer".
        Keep the main "answer" as a concise summary.
    """.trimIndent()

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
     * @return Ответ от AI модели или null в случае ошибки
     * 
     * @see <a href="https://docs.perplexity.ai/grounded-llm/chat-completions-sdk">Perplexity API - Chat Completions</a>
     */
    override suspend fun getResponse(message: String): String? {
        return getResponseWithHistory(message, emptyList())
    }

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
    override suspend fun getResponseWithHistory(message: String, history: List<MessageHistoryItem>): String? {
        return try {
            val messages = buildMessagesForRequest(message, history)
            
            // Валидация последовательности перед отправкой
            validateMessageSequence(messages)

            val request = createChatCompletionRequest(messages = messages)

            val httpResponse = client.post("${PerplexityConfig.baseUrl}/chat/completions") {
                header(HttpHeaders.Authorization, "Bearer ${PerplexityConfig.apiKey}")
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            if (!httpResponse.status.isSuccess()) {
                val errorMessage = extractErrorMessage(httpResponse)
                println("Ошибка Perplexity API (${httpResponse.status}): $errorMessage")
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

    override fun streamResponseWithHistory(
        message: String,
        history: List<MessageHistoryItem>
    ): Flow<PerplexityStreamEvent> = flow {
        val messages = buildMessagesForRequest(message, history)
        validateMessageSequence(messages)

        val request = createChatCompletionRequest(messages = messages, stream = true)

        val httpResponse = client.post("${PerplexityConfig.baseUrl}/chat/completions") {
            header(HttpHeaders.Authorization, "Bearer ${PerplexityConfig.apiKey}")
            header(HttpHeaders.Accept, "text/event-stream")
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        if (!httpResponse.status.isSuccess()) {
            val errorMessage = extractErrorMessage(httpResponse)
            throw IllegalStateException("Ошибка Perplexity API (${httpResponse.status}): $errorMessage")
        }

        val channel = httpResponse.bodyAsChannel()
        val dataBuffer = StringBuilder()
        var isDone = false

        while (!channel.isClosedForRead) {
            val line = channel.readUTF8Line() ?: break

            if (line.isBlank()) {
                if (dataBuffer.isNotEmpty()) {
                    val data = dataBuffer.toString()
                    dataBuffer.clear()

                    if (data == "[DONE]") {
                        emit(PerplexityStreamEvent.Done)
                        isDone = true
                        break
                    }

                    val jsonElement = parseStreamJson(data) ?: continue
                    val contentChunk = extractDeltaContent(jsonElement)
                    if (!contentChunk.isNullOrEmpty()) {
                        emit(PerplexityStreamEvent.ContentChunk(contentChunk))
                    }

                    val metadata = extractStreamMetadata(jsonElement)
                    if (metadata != null) {
                        emit(PerplexityStreamEvent.Metadata(metadata))
                    }
                }
                continue
            }

            if (!line.startsWith("data:")) continue
            val dataPart = line.removePrefix("data:").trimStart()
            if (dataPart.isEmpty()) continue

            if (dataBuffer.isNotEmpty()) {
                dataBuffer.append('\n')
            }
            dataBuffer.append(dataPart)
        }

        if (!isDone) {
            emit(PerplexityStreamEvent.Done)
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
    override fun extractJson(response: String): String {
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
            val jsonElement = json.parseToJsonElement(jsonString)
            val jsonObject = jsonElement.jsonObject
            
            // Проверяем тип ответа
            val typeElement = jsonObject["type"]
            val type = if (typeElement != null && typeElement is JsonPrimitive) {
                typeElement.content
            } else {
                null
            }
            if (type == "answer") {
                json.decodeFromString<PerplexityResponse>(jsonString)
            } else {
                null
            }
        } catch (e: Exception) {
            println("Ошибка при парсинге JSON ответа: ${e.message}")
            null
        }
    }

    /**
     * Парсит JSON строку в объект InteractiveQuestionResponse.
     * 
     * Извлекает JSON из ответа, удаляя обертки кода, и десериализует в структурированный объект.
     * В случае ошибки парсинга возвращает null.
     * 
     * @param response Полный ответ от AI или JSON строка
     * @return Объект InteractiveQuestionResponse или null в случае ошибки парсинга
     */
    override fun parseInteractiveQuestion(response: String): InteractiveQuestionResponse? {
        return try {
            val jsonString = extractJson(response)
            val json = Json {
                ignoreUnknownKeys = true
                isLenient = true
            }
            val jsonElement = json.parseToJsonElement(jsonString)
            val jsonObject = jsonElement.jsonObject
            
            // Проверяем тип ответа
            val typeElement = jsonObject["type"]
            val type = if (typeElement != null && typeElement is JsonPrimitive) {
                typeElement.content
            } else {
                null
            }
            if (type == "interactive_question") {
                json.decodeFromString<InteractiveQuestionResponse>(jsonString)
            } else {
                null
            }
        } catch (e: Exception) {
            println("Ошибка при парсинге интерактивного вопроса: ${e.message}")
            null
        }
    }

    /**
     * Валидирует последовательность сообщений для API.
     * После системного сообщения должны чередоваться user и assistant.
     */
    private fun validateMessageSequence(messages: List<ChatMessage>) {
        if (messages.isEmpty()) return

        // Проверяем чередование после system, если оно есть
        val startIndex = if (messages.first().role == "system") 1 else 0
        var lastRole: String? = if (startIndex == 1) "system" else null
        for (i in startIndex until messages.size) {
            val currentRole = messages[i].role
            if (lastRole != null && lastRole == currentRole && currentRole != "system") {
                println("Ошибка валидации: обнаружены два сообщения подряд с ролью $currentRole на позициях ${i-1} и $i")
                println("История сообщений:")
                messages.forEachIndexed { index, msg ->
                    println("  [$index] ${msg.role}: ${msg.content.take(50)}...")
                }
            }
            lastRole = currentRole
        }
    }

    private fun buildMessagesForRequest(
        message: String,
        history: List<MessageHistoryItem>
    ): List<ChatMessage> {
        return mutableListOf<ChatMessage>().apply {
            val systemPrompt = resolveSystemPrompt()
            if (systemPrompt.isNotBlank()) {
                add(ChatMessage(role = "system", content = systemPrompt))
            }

            // Добавляем историю, проверяя на дубликаты и правильное чередование
            var lastRole: String? = if (systemPrompt.isNotBlank()) "system" else null
            history.forEach { item ->
                // Пропускаем дубликаты (два одинаковых сообщения подряд с одинаковой ролью)
                if (lastRole != null && lastRole == item.role && lastRole != "system") {
                    println("Предупреждение: пропущен дубликат сообщения с ролью ${item.role}")
                    return@forEach
                }
                add(ChatMessage(role = item.role, content = item.content))
                lastRole = item.role
            }

            // Всегда добавляем текущее сообщение пользователя
            // Если последнее сообщение в истории - user, это ошибка в логике формирования истории
            // но мы все равно добавляем текущее сообщение, так как оно новое
            if (lastRole == "user") {
                println("Ошибка: последнее сообщение в истории уже user. Это указывает на проблему в логике формирования истории.")
                println("История: ${history.map { "${it.role}: ${it.content.take(50)}" }}")
            }
            add(ChatMessage(role = "user", content = resolveUserMessage(message)))
        }
    }

    private fun createChatCompletionRequest(
        messages: List<ChatMessage>,
        stream: Boolean? = null
    ): ChatCompletionRequest {
        return ChatCompletionRequest(
            model = PerplexityConfig.model,
            messages = messages,
            stream = stream
        )
    }

    private suspend fun extractErrorMessage(httpResponse: HttpResponse): String {
        val errorBody = httpResponse.bodyAsText()
        return try {
            val errorResponse = Json.decodeFromString<PerplexityErrorResponse>(errorBody)
            errorResponse.error?.message ?: errorResponse.message ?: errorBody
        } catch (e: Exception) {
            errorBody
        }
    }

    private fun parseStreamJson(data: String): JsonElement? {
        return try {
            Json.parseToJsonElement(data)
        } catch (e: Exception) {
            null
        }
    }

    private fun resolveSystemPrompt(): String {
        if (PerplexityConfig.systemPromptMode == SystemPromptMode.SIMPLE) {
            return ""
        }

        val basePrompt = when (PerplexityConfig.responseMode) {
            ResponseMode.DIALOG -> dialogSystemPrompt
            ResponseMode.JSON -> jsonSystemPrompt
        }

        val stepByStepPrompt = if (PerplexityConfig.systemPromptMode == SystemPromptMode.STEP_BY_STEP) {
            appendInstruction(basePrompt, stepByStepInstruction)
        } else {
            basePrompt
        }

        if (!PerplexityConfig.expertsEnabled) {
            return stepByStepPrompt
        }

        val expertsInstruction = when (PerplexityConfig.responseMode) {
            ResponseMode.DIALOG -> expertsInstructionDialog
            ResponseMode.JSON -> expertsInstructionJson
        }

        return appendInstruction(stepByStepPrompt, expertsInstruction)
    }

    private fun appendInstruction(basePrompt: String, instruction: String): String {
        return buildString {
            append(basePrompt)
            if (basePrompt.isNotBlank()) {
                append("\n\n")
            }
            append(instruction)
        }
    }

    private fun resolveUserMessage(message: String): String {
        if (PerplexityConfig.systemPromptMode != SystemPromptMode.SIMPLE) {
            return message
        }
        if (!PerplexityConfig.expertsEnabled) {
            return message
        }
        val expertsInstruction = when (PerplexityConfig.responseMode) {
            ResponseMode.DIALOG -> expertsInstructionDialog
            ResponseMode.JSON -> expertsInstructionJson
        }
        return appendInstruction(expertsInstruction, message)
    }

    private fun extractDeltaContent(jsonElement: JsonElement): String? {
        val choices = jsonElement.jsonObject["choices"]?.jsonArray ?: return null
        val delta = choices.firstOrNull()
            ?.jsonObject
            ?.get("delta")
            ?.jsonObject
            ?: return null
        val contentElement = delta["content"] ?: return null
        return (contentElement as? JsonPrimitive)?.content
    }

    private fun extractStreamMetadata(jsonElement: JsonElement): PerplexityStreamMetadata? {
        val jsonObject = jsonElement.jsonObject
        val searchResults = jsonObject["search_results"]
        val usage = jsonObject["usage"]

        if (searchResults == null && usage == null) {
            return null
        }

        return PerplexityStreamMetadata(
            searchResults = searchResults,
            usage = usage
        )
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
    val messages: List<ChatMessage>,
    val stream: Boolean? = null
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
