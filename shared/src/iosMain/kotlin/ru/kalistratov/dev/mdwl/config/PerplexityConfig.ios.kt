package ru.kalistratov.dev.mdwl.config

import platform.Foundation.NSUserDefaults

/**
 * iOS реализация конфигурации Perplexity API.
 * 
 * Использует NSUserDefaults для хранения конфигурации.
 */
actual object PerplexityConfig {
    private const val DEFAULT_MODEL = "sonar"
    private const val KEY_API_KEY = "PERPLEXITY_API_KEY"
    private const val KEY_MODEL = "PERPLEXITY_MODEL"
    private const val KEY_RESPONSE_MODE = "PERPLEXITY_RESPONSE_MODE"
    private const val DEFAULT_RESPONSE_MODE = "json"
    private const val KEY_SYSTEM_PROMPT_MODE = "PERPLEXITY_SYSTEM_PROMPT_MODE"
    private const val KEY_EXPERTS_ENABLED = "PERPLEXITY_EXPERTS_ENABLED"
    private const val DEFAULT_SYSTEM_PROMPT_MODE = "default"
    private const val DEFAULT_EXPERTS_ENABLED = "false"
    private val userDefaults = NSUserDefaults.standardUserDefaults

    private fun getString(key: String, defaultValue: String = ""): String {
        val userDefaultsValue = userDefaults.stringForKey(key)
        if (userDefaultsValue != null && userDefaultsValue.isNotEmpty()) {
            return userDefaultsValue
        }
        return defaultValue
    }
    
    /**
     * Сохраняет API ключ в UserDefaults
     */
    actual fun setApiKey(apiKey: String) {
        userDefaults.setObject(apiKey, forKey = KEY_API_KEY)
    }

    actual val apiKey: String
        get() {
            val key = getString(KEY_API_KEY)
            if (key.isNotEmpty()) {
                return key
            }
            throw IllegalStateException(
                "PERPLEXITY_API_KEY не установлен. " +
                "Установите значение через настройки приложения"
            )
        }

    actual val model: String
        get() = getString(KEY_MODEL, DEFAULT_MODEL)
    
    /**
     * Сохраняет модель в UserDefaults
     */
    actual fun setModel(model: String) {
        userDefaults.setObject(model, forKey = KEY_MODEL)
    }

    actual val baseUrl: String
        get() = "https://api.perplexity.ai"

    actual val responseMode: ResponseMode
        get() = ResponseMode.fromId(getString(KEY_RESPONSE_MODE, DEFAULT_RESPONSE_MODE))

    actual val systemPromptMode: SystemPromptMode
        get() = SystemPromptMode.fromId(getString(KEY_SYSTEM_PROMPT_MODE, DEFAULT_SYSTEM_PROMPT_MODE))

    actual val expertsEnabled: Boolean
        get() = getString(KEY_EXPERTS_ENABLED, DEFAULT_EXPERTS_ENABLED).toBooleanStrictOrNull()
            ?: DEFAULT_EXPERTS_ENABLED.toBoolean()

    actual fun setResponseMode(mode: ResponseMode) {
        userDefaults.setObject(mode.id, forKey = KEY_RESPONSE_MODE)
    }

    actual fun setSystemPromptMode(mode: SystemPromptMode) {
        userDefaults.setObject(mode.id, forKey = KEY_SYSTEM_PROMPT_MODE)
    }

    actual fun setExpertsEnabled(enabled: Boolean) {
        userDefaults.setObject(enabled.toString(), forKey = KEY_EXPERTS_ENABLED)
    }
}
