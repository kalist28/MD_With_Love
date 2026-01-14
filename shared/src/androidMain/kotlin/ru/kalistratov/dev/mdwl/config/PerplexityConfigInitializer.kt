package ru.kalistratov.dev.mdwl.config

import android.content.Context

/**
 * Инициализатор для Android конфигурации Perplexity API.
 * Используется для установки Context перед использованием PerplexityConfig.
 */
object PerplexityConfigInitializer {
    /**
     * Инициализирует конфигурацию с Android Context.
     * Должен быть вызван при запуске приложения.
     */
    fun init(context: Context) {
        (PerplexityConfig as Any).javaClass
            .getDeclaredMethod("init", Context::class.java)
            .invoke(null, context.applicationContext)
    }
}
