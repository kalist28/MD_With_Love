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
    val query: String,
    val answer: String,
    val data: List<String> = emptyList(),
    val sources: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val category: String = "general",
    val timestamp: String = ""
)

