package ru.kalistratov.dev.mdwl.service

/**
 * Интерфейс для отправки сообщений в Telegram.
 * 
 * Используется для устранения циклической зависимости между
 * TelegramBotService и MessageHandler.
 */
interface MessageSender {
    /**
     * Отправляет сообщение пользователю.
     * 
     * @param chatId ID чата для отправки сообщения
     * @param text Текст сообщения
     */
    suspend fun sendMessage(chatId: Long, text: String)

    /**
     * Отправляет сообщение пользователю и возвращает ID отправленного сообщения.
     * 
     * @param chatId ID чата для отправки сообщения
     * @param text Текст сообщения
     * @return ID отправленного сообщения или null в случае ошибки
     */
    suspend fun sendMessageWithId(chatId: Long, text: String): Long?

    /**
     * Редактирует существующее сообщение.
     * 
     * @param chatId ID чата
     * @param messageId ID сообщения для редактирования
     * @param text Новый текст сообщения
     * 
     * @see <a href="https://core.telegram.org/bots/api#editmessagetext">Telegram Bot API - editMessageText</a>
     */
    suspend fun editMessage(chatId: Long, messageId: Long, text: String)

    /**
     * Отправляет действие "печатает..." пользователю.
     * 
     * @param chatId ID чата
     */
    suspend fun sendTypingAction(chatId: Long)
}
