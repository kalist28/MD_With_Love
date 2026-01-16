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
    private const val KEY_SYSTEM_PROMPT_MODE = "system_prompt_mode"
    private const val KEY_EXPERTS_ENABLED = "experts_enabled"
    private const val DEFAULT_MODEL = "sonar"
    private const val DEFAULT_RESPONSE_MODE = "json"
    private const val DEFAULT_SYSTEM_PROMPT_MODE = "default"
    private const val DEFAULT_EXPERTS_ENABLED = "false"
    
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
            KEY_SYSTEM_PROMPT_MODE -> "PERPLEXITY_SYSTEM_PROMPT_MODE"
            KEY_EXPERTS_ENABLED -> "PERPLEXITY_EXPERTS_ENABLED"
            else -> key
        }
        val envValue = System.getenv(envKey)
        if (envValue != null && envValue.isNotEmpty()) {
            return envValue
        }
        
        return defaultValue
    }

    private fun getBoolean(key: String, defaultValue: Boolean): Boolean {
        return getString(key, defaultValue.toString()).toBooleanStrictOrNull() ?: defaultValue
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

    actual val systemPromptMode: SystemPromptMode
        get() = SystemPromptMode.fromId(getString(KEY_SYSTEM_PROMPT_MODE, DEFAULT_SYSTEM_PROMPT_MODE))

    actual val expertsEnabled: Boolean
        get() = getBoolean(KEY_EXPERTS_ENABLED, DEFAULT_EXPERTS_ENABLED.toBoolean())

    actual fun setResponseMode(mode: ResponseMode) {
        getSharedPreferences()?.edit()?.putString(KEY_RESPONSE_MODE, mode.id)?.apply()
    }

    actual fun setSystemPromptMode(mode: SystemPromptMode) {
        getSharedPreferences()?.edit()?.putString(KEY_SYSTEM_PROMPT_MODE, mode.id)?.apply()
    }

    actual fun setExpertsEnabled(enabled: Boolean) {
        getSharedPreferences()?.edit()?.putString(KEY_EXPERTS_ENABLED, enabled.toString())?.apply()
    }
}

