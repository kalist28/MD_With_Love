package ru.kalistratov.dev.mdwl.config

/**
 * JVM реализация конфигурации Perplexity API.
 * 
 * Использует переменные окружения для получения конфигурации.
 */
actual object PerplexityConfig {
    private const val DEFAULT_MODEL = "sonar"
    private const val DEFAULT_RESPONSE_MODE = "json"

    actual val apiKey: String
        get() = System.getenv("PERPLEXITY_API_KEY")
            ?: throw IllegalStateException(
                "PERPLEXITY_API_KEY не установлен. " +
                "Установите переменную окружения с API ключом от Perplexity"
            )

    actual val model: String
        get() = System.getenv("PERPLEXITY_MODEL") ?: DEFAULT_MODEL

    actual val baseUrl: String
        get() = "https://api.perplexity.ai"

    actual val responseMode: ResponseMode
        get() = ResponseMode.fromId(System.getenv("PERPLEXITY_RESPONSE_MODE") ?: DEFAULT_RESPONSE_MODE)
    
    // На JVM не сохраняем ключи (используем только переменные окружения)
    actual fun setApiKey(apiKey: String) {
        // На JVM не поддерживается сохранение ключей
    }
    
    actual fun setModel(model: String) {
        // На JVM не поддерживается сохранение модели
    }

    actual fun setResponseMode(mode: ResponseMode) {
        // На JVM не поддерживается сохранение режима
    }
}
