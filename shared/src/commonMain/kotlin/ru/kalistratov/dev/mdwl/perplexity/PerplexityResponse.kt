package ru.kalistratov.dev.mdwl.perplexity

import kotlinx.serialization.Serializable

/**
 * Модель данных для парсинга JSON ответа от Perplexity API.
 * 
 * Структура ответа фиксирована и соответствует системному промпту в PerplexityAPIService.
 * Все ключи JSON на английском языке, значения могут быть на любом языке.
 * 
 * @property query Оригинальный запрос пользователя
 * @property answer Основной ответ на вопрос
 * @property data Дополнительные данные в виде списка строк (может быть пустым)
 * @property sources Источники информации в виде списка строк (может быть пустым)
 * @property tags Теги для категоризации ответа в виде списка строк (может быть пустым)
 * @property category Категория запроса (weather, news, general, etc.)
 * @property timestamp Время ответа в формате ISO 8601
 */
@Serializable
data class PerplexityResponse(
    val type: String = "answer",
    val query: String,
    val answer: String,
    val experts: List<ExpertAnswer> = emptyList(),
    val data: List<String> = emptyList(),
    val sources: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val category: String = "general",
    val timestamp: String = ""
)

/**
 * Ответ эксперта в режиме групповых решений.
 *
 * @property name Имя или роль эксперта
 * @property answer Ответ эксперта
 */
@Serializable
data class ExpertAnswer(
    val name: String,
    val answer: String
)

/**
 * Вариант ответа на интерактивный вопрос.
 * 
 * @property id Уникальный идентификатор варианта
 * @property text Текст варианта ответа
 */
@Serializable
data class QuestionOption(
    val id: String,
    val text: String
)

/**
 * Интерактивный вопрос с вариантами ответов от AI.
 * 
 * Используется когда модель нуждается в уточнении информации от пользователя
 * перед тем, как дать финальный ответ.
 * 
 * @property question Текст вопроса от AI
 * @property options Список вариантов ответов
 * @property requiresMoreInfo Указывает, требуется ли дополнительная информация после выбора
 */
@Serializable
data class InteractiveQuestionResponse(
    val type: String = "interactive_question",
    val question: String,
    val options: List<QuestionOption>,
    val requiresMoreInfo: Boolean = true
)

/**
 * Элемент истории сообщений для передачи контекста в API.
 * 
 * @property role Роль отправителя: "user" или "assistant"
 * @property content Содержимое сообщения
 */
data class MessageHistoryItem(
    val role: String,
    val content: String
)

