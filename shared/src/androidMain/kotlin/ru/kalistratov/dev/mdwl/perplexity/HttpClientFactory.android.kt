package ru.kalistratov.dev.mdwl.perplexity

import io.ktor.client.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

actual fun createPerplexityHttpClient(): HttpClient {
    return HttpClient(Android) {
        install(HttpTimeout) {
            requestTimeoutMillis = 120_000 // 45 секунд (больше чем 30 секунд long polling)
            connectTimeoutMillis = 10000 // 10 секунд на подключение
            socketTimeoutMillis = 120_000 // 45 секунд на чтение данных
        }

        install(ContentNegotiation) {

            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }
}
