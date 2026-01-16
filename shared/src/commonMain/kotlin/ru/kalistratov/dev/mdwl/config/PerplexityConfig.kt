package ru.kalistratov.dev.mdwl.config

/**
 * Конфигурация для Perplexity API.
 * 
 * Использует expect/actual механизм для платформо-специфичной реализации.
 */
expect object PerplexityConfig {
    /**
     * API ключ Perplexity.
     * Получить можно в дашборде на https://www.perplexity.ai
     */
    val apiKey: String

    /**
     * Модель AI для использования в Perplexity API.
     * По умолчанию используется sonar (легкая модель для поиска с grounding).
     */
    val model: String

    /**
     * Base URL для Perplexity API.
     */
    val baseUrl: String

    /**
     * Режим формирования ответов (JSON или диалог).
     */
    val responseMode: ResponseMode

    /**
     * Режим системного промпта (простой, пошаговый, стандартный).
     */
    val systemPromptMode: SystemPromptMode

    /**
     * Включение режима экспертов.
     */
    val expertsEnabled: Boolean
    
    /**
     * Сохраняет API ключ (доступно на Android и iOS)
     */
    fun setApiKey(apiKey: String)
    
    /**
     * Сохраняет модель (доступно на Android и iOS)
     */
    fun setModel(model: String)

    /**
     * Сохраняет режим ответов (доступно на Android и iOS)
     */
    fun setResponseMode(mode: ResponseMode)

    /**
     * Сохраняет режим системного промпта (доступно на Android и iOS)
     */
    fun setSystemPromptMode(mode: SystemPromptMode)

    /**
     * Сохраняет режим экспертов (доступно на Android и iOS)
     */
    fun setExpertsEnabled(enabled: Boolean)
}
