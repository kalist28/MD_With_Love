plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlinx.serialization)
    application
}

group = "ru.kalistratov.dev.mdwl"
version = "1.0.0"
application {
    mainClass.set("ru.kalistratov.dev.mdwl.ApplicationKt")

    val isDevelopment: Boolean = project.ext.has("development")
    applicationDefaultJvmArgs = listOf("-Dio.ktor.development=$isDevelopment")
}

dependencies {
    // Shared модуль с Perplexity API
    implementation(project(":shared"))
    
    // Логирование
    implementation(libs.logback)
    
    // Ktor Server
    implementation(libs.ktor.serverCore)
    implementation(libs.ktor.serverNetty)
    
    // Ktor Client для работы с Telegram Bot API
    // Документация: https://ktor.io/docs/client.html
    implementation(libs.ktor.clientCore)
    implementation(libs.ktor.clientCio)
    implementation(libs.ktor.clientContentNegotiation)
    implementation(libs.ktor.serializationKotlinxJson)
    
    // Kotlinx Serialization для работы с JSON
    implementation(libs.kotlinx.serializationJson)
    
    // Kotlinx Coroutines для асинхронной работы
    implementation(libs.kotlinx.coroutinesCore)
    
    // Библиотека telegram от omarmiatello для работы с Telegram Bot API
    // GitHub: https://github.com/omarmiatello/telegram
    // Используем ktor-модуль для работы с Telegram API
    // Если библиотека недоступна, используем прямые HTTP запросы через Ktor Client
    // Telegram Bot API: https://core.telegram.org/bots/api
    
    // Тесты
    testImplementation(libs.ktor.serverTestHost)
    testImplementation(libs.kotlin.testJunit)
}