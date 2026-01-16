package ru.kalistratov.dev.mdwl.config

/**
 * JVM реализация конфигурации Perplexity API.
 * 
 * Использует переменные окружения для получения конфигурации.
 */
actual object PerplexityConfig {
    private const val DEFAULT_MODEL = "sonar"
    private const val DEFAULT_RESPONSE_MODE = "json"
    private const val DEFAULT_SYSTEM_PROMPT_MODE = "default"
    private const val DEFAULT_EXPERTS_ENABLED = "false"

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

    actual val systemPromptMode: SystemPromptMode
        get() = SystemPromptMode.fromId(
            System.getenv("PERPLEXITY_SYSTEM_PROMPT_MODE") ?: DEFAULT_SYSTEM_PROMPT_MODE
        )

    actual val expertsEnabled: Boolean
        get() = (System.getenv("PERPLEXITY_EXPERTS_ENABLED") ?: DEFAULT_EXPERTS_ENABLED)
            .toBooleanStrictOrNull()
            ?: DEFAULT_EXPERTS_ENABLED.toBoolean()
    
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

    actual fun setSystemPromptMode(mode: SystemPromptMode) {
        // На JVM не поддерживается сохранение режима
    }

    actual fun setExpertsEnabled(enabled: Boolean) {
        // На JVM не поддерживается сохранение режима
    }
}
