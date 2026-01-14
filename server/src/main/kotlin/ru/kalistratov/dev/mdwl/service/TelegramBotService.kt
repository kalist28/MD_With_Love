package ru.kalistratov.dev.mdwl.service

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.kalistratov.dev.mdwl.config.BotConfig
import ru.kalistratov.dev.mdwl.handler.MessageHandler

/**
 * Сервис для работы с Telegram Bot API.
 * 
 * Реализует long polling для получения обновлений от Telegram.
 * Использует Ktor Client для HTTP запросов к Telegram Bot API.
 * 
 * @see <a href="https://core.telegram.org/bots/api">Telegram Bot API</a>
 * @see <a href="https://core.telegram.org/bots/api#getupdates">Telegram Bot API - getUpdates</a>
 */
class TelegramBotService(
    private val messageHandler: MessageHandler
) : MessageSender {
    /**
     * HTTP клиент для запросов к Telegram Bot API.
     * 
     * Настроен с увеличенным таймаутом для поддержки long polling (timeout=30 секунд).
     * 
     * Документация Ktor Client: https://ktor.io/docs/client.html
     */
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
        
        // Увеличиваем таймаут для long polling
        // Telegram использует timeout=30 секунд, поэтому устанавливаем таймаут клиента больше
        install(HttpTimeout) {
            requestTimeoutMillis = 45000 // 45 секунд (больше чем 30 секунд long polling)
            connectTimeoutMillis = 10000 // 10 секунд на подключение
            socketTimeoutMillis = 45000 // 45 секунд на чтение данных
        }
    }

    /**
     * Токен бота для аутентификации в Telegram API.
     */
    private val botToken = BotConfig.telegramBotToken

    /**
     * Базовый URL для Telegram Bot API.
     */
    private val apiBaseUrl = "${BotConfig.TELEGRAM_API_BASE_URL}$botToken"

    /**
     * ID последнего обработанного обновления.
     * Используется для long polling - получаем только новые обновления.
     */
    private var lastUpdateId: Long = 0

    /**
     * Job для корутины long polling.
     */
    private var pollingJob: Job? = null

    /**
     * Запускает long polling для получения обновлений от Telegram.
     * 
     * Использует метод getUpdates для получения новых сообщений.
     * 
     * @see <a href="https://core.telegram.org/bots/api#getupdates">Telegram Bot API - getUpdates</a>
     */
    fun startPolling() {
        pollingJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                try {
                    // Получаем обновления от Telegram
                    // offset используется для получения только новых обновлений
                    val response: TelegramUpdatesResponse = client.get("$apiBaseUrl/getUpdates") {
                        parameter("offset", lastUpdateId + 1)
                        parameter("timeout", 30) // Long polling с таймаутом 30 секунд
                    }.body()

                    // Обрабатываем каждое обновление
                    for (update in response.result) {
                        lastUpdateId = update.updateId
                        handleUpdate(update)
                    }
                } catch (e: Exception) {
                    // Логируем ошибку и продолжаем работу
                    println("Ошибка при получении обновлений: ${e.message}")
                    delay(5000) // Ждём 5 секунд перед повторной попыткой
                }
            }
        }
    }

    /**
     * Обрабатывает одно обновление от Telegram.
     * 
     * Обрабатывает различные типы обновлений:
     * - message - обычные сообщения
     * - edited_message - отредактированные сообщения
     * - channel_post - сообщения в каналах
     * 
     * Игнорирует обновления без сообщений (например, callback_query, deleted_messages и т.д.)
     * 
     * @param update Обновление от Telegram Bot API
     * 
     * @see <a href="https://core.telegram.org/bots/api#update">Telegram Bot API - Update</a>
     */
    private suspend fun handleUpdate(update: TelegramUpdate) {
        // Обрабатываем различные типы сообщений
        // Приоритет: message > edited_message > channel_post
        val message = update.message 
            ?: update.editedMessage 
            ?: update.channelPost
        
        // Если обновление не содержит сообщения, игнорируем его
        // Это может быть callback_query, deleted_messages или другие типы обновлений
        if (message == null) {
            return
        }

        // Отправляем обновление в обработчик сообщений
        messageHandler.handleMessage(message)
    }

    /**
     * Отправляет сообщение пользователю.
     * 
     * @param chatId ID чата для отправки сообщения
     * @param text Текст сообщения
     * 
     * @see <a href="https://core.telegram.org/bots/api#sendmessage">Telegram Bot API - sendMessage</a>
     */
    override suspend fun sendMessage(chatId: Long, text: String) {
        sendMessageWithId(chatId, text) // Используем общий метод
    }

    /**
     * Отправляет сообщение пользователю и возвращает ID отправленного сообщения.
     * 
     * @param chatId ID чата для отправки сообщения
     * @param text Текст сообщения
     * @return ID отправленного сообщения или null в случае ошибки
     * 
     * @see <a href="https://core.telegram.org/bots/api#sendmessage">Telegram Bot API - sendMessage</a>
     */
    override suspend fun sendMessageWithId(chatId: Long, text: String): Long? = run {
        try {
            val response: TelegramResponse<TelegramSentMessage> = client.post("$apiBaseUrl/sendMessage") {
                contentType(ContentType.Application.Json)
                setBody(
                    SendMessageRequest(
                        chatId = chatId,
                        text = text
                    )
                )
            }.body()

            return if (response.ok && response.result != null) {
                response.result.messageId
            } else {
                println("Ошибка при отправке сообщения: ответ не успешен")
                null
            }
        } catch (e: Exception) {
            println("Ошибка при отправке сообщения: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    /**
     * Редактирует существующее сообщение.
     * 
     * @param chatId ID чата
     * @param messageId ID сообщения для редактирования
     * @param text Новый текст сообщения
     * 
     * @see <a href="https://core.telegram.org/bots/api#editmessagetext">Telegram Bot API - editMessageText</a>
     */
    override suspend fun editMessage(chatId: Long, messageId: Long, text: String) {
        try {
            client.post("$apiBaseUrl/editMessageText") {
                contentType(ContentType.Application.Json)
                setBody(
                    EditMessageTextRequest(
                        chatId = chatId,
                        messageId = messageId,
                        text = text
                    )
                )
            }
        } catch (e: Exception) {
            println("Ошибка при редактировании сообщения: ${e.message}")
            e.printStackTrace()
        }
    }

    /**
     * Отправляет действие "печатает..." пользователю.
     * 
     * @param chatId ID чата
     * 
     * @see <a href="https://core.telegram.org/bots/api#sendchataction">Telegram Bot API - sendChatAction</a>
     */
    override suspend fun sendTypingAction(chatId: Long) {
        try {
            client.post("$apiBaseUrl/sendChatAction") {
                contentType(ContentType.Application.Json)
                setBody(
                    SendChatActionRequest(
                        chatId = chatId,
                        action = "typing"
                    )
                )
            }
        } catch (e: Exception) {
            // Игнорируем ошибки при отправке действия
            // Это не критично для работы бота
        }
    }

    /**
     * Останавливает long polling и закрывает HTTP клиент.
     */
    suspend fun stop() {
        pollingJob?.cancel()
        pollingJob?.join()
        client.close()
    }
}

/**
 * Ответ от Telegram API при запросе getUpdates.
 * 
 * @see <a href="https://core.telegram.org/bots/api#getupdates">Telegram Bot API - getUpdates</a>
 */
@Serializable
private data class TelegramUpdatesResponse(
    val ok: Boolean,
    val result: List<TelegramUpdate>
)

/**
 * Обновление от Telegram Bot API.
 * 
 * Telegram API может возвращать различные типы обновлений:
 * - message - обычное сообщение
 * - edited_message - отредактированное сообщение
 * - channel_post - сообщение в канале
 * - callback_query - callback query от inline кнопок
 * - и другие типы
 * 
 * Поле message опционально, так как не все типы обновлений содержат сообщения.
 * 
 * @see <a href="https://core.telegram.org/bots/api#update">Telegram Bot API - Update</a>
 */
@Serializable
private data class TelegramUpdate(
    @SerialName("update_id")
    val updateId: Long,
    val message: TelegramMessage? = null,
    @SerialName("edited_message")
    val editedMessage: TelegramMessage? = null,
    @SerialName("channel_post")
    val channelPost: TelegramMessage? = null,
    @SerialName("callback_query")
    val callbackQuery: TelegramCallbackQuery? = null
)

/**
 * Сообщение от Telegram.
 * 
 * @see <a href="https://core.telegram.org/bots/api#message">Telegram Bot API - Message</a>
 */
@Serializable
data class TelegramMessage(
    @SerialName("message_id")
    val messageId: Long,
    val from: TelegramUser?,
    val chat: TelegramChat,
    val date: Long,
    val text: String?,
    val entities: List<TelegramMessageEntity>? = null
)

/**
 * Пользователь Telegram.
 * 
 * @see <a href="https://core.telegram.org/bots/api#user">Telegram Bot API - User</a>
 */
@Serializable
data class TelegramUser(
    val id: Long,
    @SerialName("is_bot")
    val isBot: Boolean,
    @SerialName("first_name")
    val firstName: String,
    val username: String? = null
)

/**
 * Чат Telegram.
 * 
 * @see <a href="https://core.telegram.org/bots/api#chat">Telegram Bot API - Chat</a>
 */
@Serializable
data class TelegramChat(
    val id: Long,
    val type: String,
    val title: String? = null,
    val username: String? = null,
    @SerialName("first_name")
    val firstName: String? = null,
    @SerialName("last_name")
    val lastName: String? = null
)

/**
 * Сущность в сообщении (команда, упоминание и т.д.).
 */
@Serializable
data class TelegramMessageEntity(
    val offset: Int,
    val length: Int,
    val type: String
)

/**
 * Запрос для отправки сообщения.
 * 
 * @see <a href="https://core.telegram.org/bots/api#sendmessage">Telegram Bot API - sendMessage</a>
 */
@Serializable
private data class SendMessageRequest(
    @SerialName("chat_id")
    val chatId: Long,
    val text: String,
    @SerialName("parse_mode")
    val parseMode: String? = "MarkdownV2"
)

/**
 * Запрос для отправки действия чата.
 * 
 * @see <a href="https://core.telegram.org/bots/api#sendchataction">Telegram Bot API - sendChatAction</a>
 */
@Serializable
private data class SendChatActionRequest(
    @SerialName("chat_id")
    val chatId: Long,
    val action: String
)

/**
 * Общий ответ от Telegram API.
 */
@Serializable
private data class TelegramResponse<T>(
    val ok: Boolean,
    val result: T?
)

/**
 * Отправленное сообщение от Telegram.
 */
@Serializable
private data class TelegramSentMessage(
    @SerialName("message_id")
    val messageId: Long,
    val from: TelegramUser?,
    val chat: TelegramChat,
    val date: Long,
    val text: String?
)

/**
 * Запрос для редактирования текста сообщения.
 * 
 * @see <a href="https://core.telegram.org/bots/api#editmessagetext">Telegram Bot API - editMessageText</a>
 */
@Serializable
private data class EditMessageTextRequest(
    @SerialName("chat_id")
    val chatId: Long,
    @SerialName("message_id")
    val messageId: Long,
    val text: String,
    @SerialName("parse_mode")
    val parseMode: String? = "MarkdownV2"
)

/**
 * Callback query от Telegram (для inline кнопок).
 * 
 * Используется для обработки нажатий на inline кнопки.
 * 
 * @see <a href="https://core.telegram.org/bots/api#callbackquery">Telegram Bot API - CallbackQuery</a>
 */
@Serializable
private data class TelegramCallbackQuery(
    val id: String,
    val from: TelegramUser? = null,
    val message: TelegramMessage? = null,
    @SerialName("data")
    val data: String? = null
)
