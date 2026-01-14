package ru.kalistratov.dev.mdwl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import ru.kalistratov.dev.mdwl.perplexity.createPerplexityAPIService
import ru.kalistratov.dev.mdwl.ui.App
import ru.kalistratov.dev.mdwl.viewmodel.ChatViewModel

/**
 * Главная Activity для Android приложения
 */
class MainActivity : ComponentActivity() {
    private val perplexityService = createPerplexityAPIService()
    private val viewModel = ChatViewModel(perplexityService)
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Конфигурация инициализируется в Application.onCreate()
        
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    App(viewModel = viewModel)
                }
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Закрываем HTTP клиент при уничтожении Activity
        // В реальном приложении лучше использовать lifecycle-aware компоненты
    }
}
