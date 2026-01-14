package ru.kalistratov.dev.mdwl.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable

/**
 * Android реализация открытия URL в браузере.
 * 
 * Использует Context из CompositionLocal для открытия Intent.
 */
actual fun openUrl(url: String) {
    // Для Android нужно получать Context в Composable контексте
    // Используем глобальный Application Context как fallback
    try {
        val context = getApplicationContext()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (e: Exception) {
        println("Error opening URL: ${e.message}")
    }
}

/**
 * Получает Application Context для открытия URL.
 * Использует рефлексию для доступа к Application из любого контекста.
 */
private fun getApplicationContext(): Context {
    return try {
        val activityThread = Class.forName("android.app.ActivityThread")
        val currentApplication = activityThread.getMethod("currentApplication")
        currentApplication.invoke(null) as Context
    } catch (e: Exception) {
        throw RuntimeException("Unable to get Application Context", e)
    }
}

