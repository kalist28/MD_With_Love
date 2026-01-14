package ru.kalistratov.dev.mdwl.perplexity

import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

/**
 * Factory для создания HTTP клиента для Perplexity API.
 * Использует expect/actual для платформо-специфичной реализации.
 */
expect fun createPerplexityHttpClient(): HttpClient
