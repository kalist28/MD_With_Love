package ru.kalistratov.dev.mdwl.config

/**
 * Конфигурация для Telegram бота и Perplexity API.
 * 
 * Хранит настройки, необходимые для работы бота:
 * - Токен Telegram бота (получить у @BotFather)
 * - API ключ Perplexity (получить в дашборде на https://www.perplexity.ai)
 * - Модель AI для использования (по умолчанию sonar)
 * 
 * Конфигурация читается из переменных окружения.
 * 
 * @see <a href="https://docs.perplexity.ai/getting-started/overview">Perplexity API - Overview</a>
 * @see <a href="https://core.telegram.org/bots/api">Telegram Bot API</a>
 */
object BotConfig {
    /**
     * Токен Telegram бота.
     * Получить можно у @BotFather в Telegram.
     * 
     * Переменная окружения: TELEGRAM_BOT_TOKEN
     */
    val telegramBotToken: String = System.getenv("TELEGRAM_BOT_TOKEN")
        ?: throw IllegalStateException(
            "TELEGRAM_BOT_TOKEN не установлен. " +
            "Установите переменную окружения с токеном бота от @BotFather"
        )

    /**
     * API ключ Perplexity.
     * Получить можно в дашборде на https://www.perplexity.ai
     * 
     * Переменная окружения: PERPLEXITY_API_KEY
     * 
     * @see <a href="https://docs.perplexity.ai/getting-started/overview">Perplexity API - Getting Started</a>
     */
    val perplexityApiKey: String = System.getenv("PERPLEXITY_API_KEY")
        ?: throw IllegalStateException(
            "PERPLEXITY_API_KEY не установлен. " +
            "Установите переменную окружения с API ключом от Perplexity"
        )

    /**
     * Модель AI для использования в Perplexity API.
     * По умолчанию используется sonar (легкая модель для поиска с grounding).
     * 
     * Доступные модели (согласно документации https://docs.perplexity.ai/getting-started/models):
     * 
     * Search модели (для быстрых фактологических запросов):
     * - sonar - легкая, экономичная модель для поиска с grounding
     * - sonar-pro - продвинутая модель для поиска с поддержкой сложных запросов и follow-ups
     * 
     * Reasoning модели (для сложных многошаговых задач):
     * - sonar-reasoning-pro - модель для точного рассуждения с Chain of Thought (CoT)
     * 
     * Research модели (для глубокого анализа и детальных отчетов):
     * - sonar-deep-research - экспертная модель для глубокого исследования с exhaustive поиском
     * 
     * Переменная окружения: PERPLEXITY_MODEL (опционально)
     * 
     * @see <a href="https://docs.perplexity.ai/getting-started/models">Perplexity API - Models</a>
     */
    val perplexityModel: String = System.getenv("PERPLEXITY_MODEL") ?: "sonar"

    /**
     * Base URL для Perplexity API.
     * 
     * @see <a href="https://docs.perplexity.ai/getting-started/overview">Perplexity API - Overview</a>
     */
    const val PERPLEXITY_BASE_URL = "https://api.perplexity.ai"

    /**
     * Base URL для Telegram Bot API.
     * 
     * @see <a href="https://core.telegram.org/bots/api">Telegram Bot API</a>
     */
    const val TELEGRAM_API_BASE_URL = "https://api.telegram.org/bot"
}
