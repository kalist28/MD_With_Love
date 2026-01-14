package ru.kalistratov.dev.mdwl

import android.app.Application
import ru.kalistratov.dev.mdwl.config.PerplexityConfig

/**
 * Application класс для инициализации конфигурации
 */
class MdwlApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Инициализируем конфигурацию с Application Context
        // Используем рефлексию для вызова метода init из Android реализации
        try {
            val configClass = PerplexityConfig::class.java
            val initMethod = configClass.getDeclaredMethod("init", android.content.Context::class.java)
            initMethod.isAccessible = true
            initMethod.invoke(null, applicationContext)
            android.util.Log.d("MdwlApplication", "PerplexityConfig успешно инициализирован")
        } catch (e: Exception) {
            android.util.Log.w("MdwlApplication", "Не удалось инициализировать PerplexityConfig: ${e.message}")
            e.printStackTrace()
        }
        
        // Читаем ключ из BuildConfig и устанавливаем его
        try {
            val buildConfigClass = Class.forName("ru.kalistratov.dev.mdwl.BuildConfig")
            val apiKeyField = buildConfigClass.getField("PERPLEXITY_API_KEY")
            val apiKey = apiKeyField.get(null) as? String
            if (!apiKey.isNullOrEmpty()) {
                PerplexityConfig.setApiKey(apiKey)
                android.util.Log.d("MdwlApplication", "API ключ из BuildConfig установлен")
            }
            
            val modelField = buildConfigClass.getField("PERPLEXITY_MODEL")
            val model = modelField.get(null) as? String
            if (!model.isNullOrEmpty()) {
                PerplexityConfig.setModel(model)
                android.util.Log.d("MdwlApplication", "Модель из BuildConfig установлена: $model")
            }
        } catch (e: Exception) {
            android.util.Log.w("MdwlApplication", "Не удалось прочитать BuildConfig: ${e.message}")
        }
    }
}
