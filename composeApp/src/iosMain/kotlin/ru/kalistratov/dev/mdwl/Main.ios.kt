package ru.kalistratov.dev.mdwl

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import ru.kalistratov.dev.mdwl.perplexity.createPerplexityAPIService
import ru.kalistratov.dev.mdwl.ui.App
import ru.kalistratov.dev.mdwl.viewmodel.ChatViewModel

/**
 * Точка входа для iOS приложения
 */
fun MainViewController(): UIViewController {
    val perplexityService = createPerplexityAPIService()
    val viewModel = ChatViewModel(perplexityService)
    
    return ComposeUIViewController {
        App(viewModel = viewModel)
    }
}
