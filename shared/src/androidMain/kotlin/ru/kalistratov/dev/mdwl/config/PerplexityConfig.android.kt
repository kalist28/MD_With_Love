package ru.kalistratov.dev.mdwl.config

import android.content.Context
import android.content.SharedPreferences

/**
 * Android реализация конфигурации Perplexity API.
 * 
 * Использует SharedPreferences для хранения API ключа.
 * Для получения Context можно использовать Application Context.
 */
actual object PerplexityConfig {
    private const val PREFS_NAME = "perplexity_config"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_RESPONSE_MODE = "response_mode"
    private const val DEFAULT_MODEL = "sonar"
    private const val DEFAULT_RESPONSE_MODE = "json"
    
    // Хранилище для Context (должен быть установлен при инициализации приложения)
    private var context: Context? = null
    
    /**
     * Инициализирует конфигурацию с Android Context.
     * Должен быть вызван при запуске приложения.
     * Это платформо-специфичный метод, не часть expect/actual.
     * Используется @JvmStatic для создания статического метода в Java.
     */
    @JvmStatic
    fun init(context: Context) {
        this.context = context.applicationContext
    }
    
    private fun getSharedPreferences(): SharedPreferences? {
        return context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    private fun getString(key: String, defaultValue: String = ""): String {
        // Сначала пытаемся получить из SharedPreferences
        val prefs = getSharedPreferences()
        val prefsValue = prefs?.getString(key, null)
        if (prefsValue != null && prefsValue.isNotEmpty()) {
            return prefsValue
        }
        
        // Fallback на переменные окружения (для тестирования)
        val envKey = when (key) {
            KEY_API_KEY -> "PERPLEXITY_API_KEY"
            KEY_MODEL -> "PERPLEXITY_MODEL"
            KEY_RESPONSE_MODE -> "PERPLEXITY_RESPONSE_MODE"
            else -> key
        }
        val envValue = System.getenv(envKey)
        if (envValue != null && envValue.isNotEmpty()) {
            return envValue
        }
        
        return defaultValue
    }
    
    /**
     * Сохраняет API ключ в SharedPreferences
     */
    actual fun setApiKey(apiKey: String) {
        getSharedPreferences()?.edit()?.putString(KEY_API_KEY, apiKey)?.apply()
    }
    
    actual val apiKey: String
        get() {
            val key = getString(KEY_API_KEY)
            if (key.isNotEmpty()) {
                return key
            }
            throw IllegalStateException(
                "PERPLEXITY_API_KEY не установлен. " +
                "Установите API ключ в настройках приложения"
            )
        }

    actual val model: String
        get() = getString(KEY_MODEL, DEFAULT_MODEL)
    
    /**
     * Сохраняет модель в SharedPreferences
     */
    actual fun setModel(model: String) {
        getSharedPreferences()?.edit()?.putString(KEY_MODEL, model)?.apply()
    }

    actual val baseUrl: String
        get() = "https://api.perplexity.ai"

    actual val responseMode: ResponseMode
        get() = ResponseMode.fromId(getString(KEY_RESPONSE_MODE, DEFAULT_RESPONSE_MODE))

    actual fun setResponseMode(mode: ResponseMode) {
        getSharedPreferences()?.edit()?.putString(KEY_RESPONSE_MODE, mode.id)?.apply()
    }
}

