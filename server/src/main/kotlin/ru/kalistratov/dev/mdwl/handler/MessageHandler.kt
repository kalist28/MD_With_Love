package ru.kalistratov.dev.mdwl.handler

import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import ru.kalistratov.dev.mdwl.service.MessageSender
import ru.kalistratov.dev.mdwl.service.PerplexityAPIService
import ru.kalistratov.dev.mdwl.service.TelegramMessage

/**
 * Обработчик сообщений от Telegram.
 * 
 * Обрабатывает команды и текстовые сообщения от пользователей.
 * Команды обрабатываются напрямую, текстовые сообщения отправляются в Perplexity API.
 * 
 * @see <a href="https://core.telegram.org/bots/api#botcommand">Telegram Bot API - Commands</a>
 */
class MessageHandler(
    private val messageSender: MessageSender,
    private val perplexityAPIService: PerplexityAPIService
) {
    /**
     * Область видимости для корутин обработки сообщений.
     */
    private val scope = CoroutineScope(Dispatchers.Default)

    /**
     * Обрабатывает входящее сообщение от пользователя.
     * 
     * Определяет тип сообщения (команда или обычный текст) и вызывает соответствующий обработчик.
     * 
     * @param message Сообщение от Telegram
     */
    fun handleMessage(message: TelegramMessage) {
        // Игнорируем сообщения от ботов
        if (message.from?.isBot == true) {
            return
        }

        val text = message.text ?: return
        val chatId = message.chat.id

        // Проверяем, является ли сообщение командой
        if (text.startsWith("/")) {
            handleCommand(message, text)
        } else {
            // Обрабатываем обычное текстовое сообщение
            handleTextMessage(chatId, text)
        }
    }

    /**
     * Обрабатывает команды от пользователя.
     * 
     * Поддерживаемые команды:
     * - /start - приветственное сообщение
     * - /help - справка по использованию бота
     * 
     * @param message Сообщение с командой
     * @param commandText Текст команды
     * 
     * @see <a href="https://core.telegram.org/bots/api#botcommand">Telegram Bot API - Commands</a>
     */
    private fun handleCommand(message: TelegramMessage, commandText: String) {
        scope.launch {
            val chatId = message.chat.id
            val command = commandText.split(" ")[0].lowercase()

            when (command) {
                "/start" -> {
                    val response = """
                        👋 Привет! Я бот-помощник на основе AI.
                        
                        Просто отправь мне любое сообщение, и я постараюсь помочь тебе!
                        
                        Используй /help для получения справки.
                    """.trimIndent()
                    messageSender.sendMessage(chatId, response)
                }
                "/help" -> {
                    val response = """
                        📚 Справка по использованию бота:
                        
                        • Просто отправь мне любое текстовое сообщение, и я отвечу на него
                        • Я использую Perplexity AI для генерации ответов с актуальной информацией из интернета
                        • Команды:
                          /start - начать работу с ботом
                          /help - показать эту справку
                        
                        Приятного общения! 😊
                    """.trimIndent()
                    messageSender.sendMessage(chatId, response)
                }
                else -> {
                    // Неизвестная команда
                    messageSender.sendMessage(
                        chatId,
                        "❓ Неизвестная команда. Используй /help для справки."
                    )
                }
            }
        }
    }

    /**
     * Обрабатывает обычное текстовое сообщение.
     * 
     * Отправляет сообщение в Perplexity API и возвращает ответ пользователю.
     * Perplexity автоматически выполняет веб-поиск для получения актуальной информации.
     * 
     * Логика работы:
     * 1. Отправляет сообщение "Думаю..." и получает его message_id
     * 2. Отправляет запрос в Perplexity API
     * 3. После получения ответа редактирует сообщение "Думаю..." на финальный ответ
     * 
     * @param chatId ID чата для отправки ответа
     * @param text Текст сообщения от пользователя
     */
    private fun handleTextMessage(chatId: Long, text: String) {
        scope.launch {
            var thinkingMessageId: Long? = null
            
            try {
                // Отправляем сообщение "Думаю..." и получаем его ID
                // Это сообщение будет заменено на финальный ответ
                thinkingMessageId = messageSender.sendMessageWithId(chatId, "Думаю...")

                // Отправляем сообщение в Perplexity API и получаем ответ
                // Perplexity автоматически выполняет веб-поиск для актуальной информации
                // Документация: https://docs.perplexity.ai/grounded-llm/chat-completions-sdk
                val response = perplexityAPIService.getResponse(text)

                if (response != null) {
                    // Извлекаем только JSON часть из ответа (убираем обертки и текст после JSON)
                    val extractedJson = perplexityAPIService.extractJson(response)
                    // Форматируем JSON для лучшей читаемости
                    val formattedResponse = perplexityAPIService.formatJson(extractedJson)
                    // Оборачиваем JSON в блок кода для корректного отображения в Telegram (используем просто ```)
                    val jsonCodeBlock = "```\n$formattedResponse\n```"
                    
                    // Если сообщение "Думаю..." было отправлено, редактируем его
                    if (thinkingMessageId != null) {
                        messageSender.editMessage(chatId, thinkingMessageId, jsonCodeBlock)
                    } else {
                        // Если не удалось отправить "Думаю...", отправляем ответ как новое сообщение
                        messageSender.sendMessage(chatId, jsonCodeBlock)
                    }
                } else {
                    // Ошибка при получении ответа от Perplexity API
                    val errorMessage = "❌ Извините, произошла ошибка при обработке вашего запроса. " +
                        "Попробуйте позже."
                    
                    if (thinkingMessageId != null) {
                        messageSender.editMessage(chatId, thinkingMessageId, errorMessage)
                    } else {
                        messageSender.sendMessage(chatId, errorMessage)
                    }
                }
            } catch (e: Exception) {
                // Обработка неожиданных ошибок
                println("Ошибка при обработке сообщения: ${e.message}")
                e.printStackTrace()
                
                val errorMessage = "❌ Произошла ошибка. Попробуйте позже."
                if (thinkingMessageId != null) {
                    messageSender.editMessage(chatId, thinkingMessageId, errorMessage)
                } else {
                    messageSender.sendMessage(chatId, errorMessage)
                }
            }
        }
    }
}

