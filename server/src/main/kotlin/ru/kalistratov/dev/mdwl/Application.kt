package ru.kalistratov.dev.mdwl

import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.runBlocking
import ru.kalistratov.dev.mdwl.handler.MessageHandler
import ru.kalistratov.dev.mdwl.perplexity.PerplexityAPIService
import ru.kalistratov.dev.mdwl.service.TelegramBotService

/**
 * Точка входа в приложение.
 * 
 * Запускает Ktor сервер и инициализирует Telegram бота.
 */
fun main() {
    embeddedServer(Netty, port = SERVER_PORT, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

/**
 * Модуль приложения Ktor.
 * 
 * Настраивает маршруты и инициализирует Telegram бота.
 * Бот работает в фоновом режиме, обрабатывая сообщения от пользователей.
 */
fun Application.module() {
    // Инициализируем сервисы
    // Сначала создаём PerplexityAPIService
    val perplexityAPIService = PerplexityAPIService()
    
    // Создаём временный объект для MessageHandler
    // Используем lateinit для правильной инициализации
    lateinit var telegramBotService: TelegramBotService
    
    // Создаём MessageHandler с временной ссылкой на MessageSender
    val messageHandler = MessageHandler(
        messageSender = object : ru.kalistratov.dev.mdwl.service.MessageSender {
            override suspend fun sendMessage(chatId: Long, text: String) {
                telegramBotService.sendMessage(chatId, text)
            }
            
            override suspend fun sendMessageWithId(chatId: Long, text: String): Long? {
                return telegramBotService.sendMessageWithId(chatId, text)
            }
            
            override suspend fun editMessage(chatId: Long, messageId: Long, text: String) {
                telegramBotService.editMessage(chatId, messageId, text)
            }
            
            override suspend fun sendTypingAction(chatId: Long) {
                telegramBotService.sendTypingAction(chatId)
            }
        },
        perplexityAPIService = perplexityAPIService
    )
    
    // Теперь создаём правильный TelegramBotService
    telegramBotService = TelegramBotService(messageHandler)
    
    // Запускаем Telegram бота
    telegramBotService.startPolling()
    
    // Настраиваем маршруты для Ktor сервера
    routing {
        get("/") {
            call.respondText("Telegram Bot is running!")
        }
        
        get("/health") {
            call.respondText("OK")
        }
    }
    
    // Обработка завершения работы приложения
    environment.monitor.subscribe(ApplicationStopped) {
        runBlocking {
            telegramBotService.stop()
            perplexityAPIService.close()
        }
    }
}