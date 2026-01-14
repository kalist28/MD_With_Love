# Telegram Bot с Perplexity API

Это Kotlin Multiplatform проект для создания Telegram бота-помощника, использующего Perplexity API (OpenAI-совместимый API) для генерации ответов с веб-поиском.

## Описание

Telegram бот, который работает как упрощенный аналог ChatGPT с веб-поиском. Бот обрабатывает сообщения от пользователей и отправляет их в Perplexity API для генерации ответов с использованием актуальной информации из интернета.

## Архитектура

Проект состоит из следующих компонентов:

- **BotConfig** - конфигурация бота (токены, настройки)
- **PerplexityAPIService** - сервис для взаимодействия с Perplexity API
- **TelegramBotService** - сервис для работы с Telegram Bot API
- **MessageHandler** - обработчик сообщений и команд

## Настройка

### 1. Получение токенов

#### Telegram Bot Token

1. Откройте Telegram и найдите [@BotFather](https://t.me/BotFather)
2. Отправьте команду `/newbot`
3. Следуйте инструкциям для создания бота
4. Сохраните полученный токен

#### Perplexity API Key

1. Зарегистрируйтесь на [perplexity.ai](https://www.perplexity.ai)
2. Получите API ключ в дашборде
3. Сохраните API ключ

### 2. Установка переменных окружения

#### Для серверного приложения (JVM)

Перед запуском серверного приложения необходимо установить следующие переменные окружения:

```bash
# Токен Telegram бота (обязательно)
export TELEGRAM_BOT_TOKEN="your_telegram_bot_token"

# API ключ Perplexity (обязательно)
export PERPLEXITY_API_KEY="your_perplexity_api_key"

# Модель AI (опционально, по умолчанию: sonar)
export PERPLEXITY_MODEL="sonar"
```

#### Для Android приложения

Android приложение поддерживает несколько способов настройки API ключа:

**Способ 1: Через local.properties (рекомендуется для разработки)**

Добавьте в файл `local.properties` в корне проекта:

```properties
# SDK location (уже должно быть)
sdk.dir=/path/to/android/sdk

# Perplexity API настройки
perplexity.api.key=your_perplexity_api_key
perplexity.model=sonar
```

**Способ 2: Через переменные окружения**

Установите переменные окружения перед запуском приложения:

```bash
export PERPLEXITY_API_KEY="your_perplexity_api_key"
export PERPLEXITY_MODEL="sonar"
```

**Способ 3: Через SharedPreferences (в коде приложения)**

API ключ можно установить программно через метод `PerplexityConfig.setApiKey()` в коде приложения.

**Приоритет источников конфигурации:**
1. SharedPreferences (настройки приложения)
2. BuildConfig (из local.properties)
3. Переменные окружения

### 3. Настройка в IDE

Если вы используете IDE (IntelliJ IDEA, Android Studio), вы можете настроить переменные окружения в конфигурации запуска:

1. Откройте Run/Debug Configurations
2. Выберите конфигурацию для запуска
3. В разделе "Environment variables" добавьте переменные:
   - `TELEGRAM_BOT_TOKEN=your_token` (для серверного приложения)
   - `PERPLEXITY_API_KEY=your_key`
   - `PERPLEXITY_MODEL=sonar` (опционально, по умолчанию используется `sonar`)

## Сборка и запуск

### Сборка проекта

```bash
# macOS/Linux
./gradlew :server:build

# Windows
.\gradlew.bat :server:build
```

### Запуск сервера

```bash
# macOS/Linux
  ./gradlew :server:run

# Windows
  .\gradlew.bat :server:run
  ```

Или используйте конфигурацию запуска в вашей IDE.

После запуска бот начнет работать и обрабатывать сообщения от пользователей.

## Использование

### Команды бота

- `/start` - начать работу с ботом, получить приветственное сообщение
- `/help` - получить справку по использованию бота

### Отправка сообщений

Просто отправьте боту любое текстовое сообщение. Бот покажет сообщение "Думаю..." и после получения ответа от Perplexity API заменит его на финальный ответ. Бот использует AI модель от Perplexity с актуальной информацией из интернета.

### Доступные модели Perplexity

По умолчанию используется модель `sonar` (самая экономичная). Вы можете изменить модель через переменную окружения `PERPLEXITY_MODEL`:

**Search модели** (для быстрых фактологических запросов):
- `sonar` - легкая, экономичная модель для поиска (по умолчанию)
- `sonar-pro` - продвинутая модель для сложных запросов

**Reasoning модели** (для сложных многошаговых задач):
- `sonar-reasoning-pro` - модель для точного рассуждения

**Research модели** (для глубокого анализа):
- `sonar-deep-research` - экспертная модель для глубокого исследования

Подробнее о моделях: [Perplexity API - Models](https://docs.perplexity.ai/getting-started/models)

## Технологии

- **Kotlin Multiplatform** - мультиплатформенная разработка
- **Ktor** - асинхронный веб-фреймворк для Kotlin
  - [Ktor Documentation](https://ktor.io/docs/client.html)
- **Ktor Client** - HTTP клиент для работы с API
- **Kotlinx Serialization** - сериализация JSON
- **Kotlinx Coroutines** - асинхронное программирование
- **Perplexity API** - OpenAI-совместимый API с веб-поиском
  - [Perplexity API - Overview](https://docs.perplexity.ai/getting-started/overview)
  - [Perplexity API - Chat Completions](https://docs.perplexity.ai/grounded-llm/chat-completions-sdk)
  - [Perplexity API - Models](https://docs.perplexity.ai/grounded-llm/models)
- **Telegram Bot API** - API для работы с Telegram ботами
  - [Telegram Bot API Documentation](https://core.telegram.org/bots/api)

## Структура проекта

```
MDWL/
├── server/
│   └── src/
│       └── main/
│           └── kotlin/
│               └── ru/
│                   └── kalistratov/
│                       └── dev/
│                           └── mdwl/
│                               ├── Application.kt          # Точка входа
│                               ├── config/
│                               │   └── BotConfig.kt        # Конфигурация
│                               ├── service/
│                               │   ├── MessageSender.kt    # Интерфейс для отправки сообщений
│                               │   ├── PerplexityAPIService.kt # Сервис Perplexity API
│                               │   └── TelegramBotService.kt # Сервис Telegram
│                               └── handler/
│                                   └── MessageHandler.kt   # Обработчик сообщений
└── gradle/
    └── libs.versions.toml          # Версии зависимостей
```

## Документация

### Perplexity API

- [Overview](https://docs.perplexity.ai/getting-started/overview)
- [Getting Started](https://docs.perplexity.ai/getting-started/overview)
- [Chat Completions SDK](https://docs.perplexity.ai/grounded-llm/chat-completions-sdk)
- [Models](https://docs.perplexity.ai/grounded-llm/models)
- [OpenAI Compatibility](https://docs.perplexity.ai/grounded-llm/openai-compatibility)
- [Streaming](https://docs.perplexity.ai/grounded-llm/chat-completions-sdk)

### Telegram Bot API

- [Документация](https://core.telegram.org/bots/api)
- [getUpdates](https://core.telegram.org/bots/api#getupdates)
- [sendMessage](https://core.telegram.org/bots/api#sendmessage)
- [editMessageText](https://core.telegram.org/bots/api#editmessagetext)
- [sendChatAction](https://core.telegram.org/bots/api#sendchataction)
- [Commands](https://core.telegram.org/bots/api#botcommand)

### Ktor

- [Ktor Client Documentation](https://ktor.io/docs/client.html)

## Troubleshooting

### Ошибка: "TELEGRAM_BOT_TOKEN не установлен"

Убедитесь, что переменная окружения `TELEGRAM_BOT_TOKEN` установлена и содержит корректный токен бота.

### Ошибка: "PERPLEXITY_API_KEY не установлен"

**Для серверного приложения:**
Убедитесь, что переменная окружения `PERPLEXITY_API_KEY` установлена и содержит корректный API ключ от Perplexity.

**Для Android приложения:**
Убедитесь, что API ключ установлен одним из способов:
1. Добавлен в `local.properties` как `perplexity.api.key=your_key`
2. Установлена переменная окружения `PERPLEXITY_API_KEY`
3. Установлен через `PerplexityConfig.setApiKey()` в коде приложения

Примечание: Android приложение автоматически инициализирует конфигурацию при запуске через `MdwlApplication`.

### Ошибка: "Invalid model"

Если вы видите ошибку о неверной модели, проверьте:
1. Что имя модели соответствует документации Perplexity
2. Что модель доступна для вашего API ключа
3. Используйте одну из доступных моделей: `sonar`, `sonar-pro`, `sonar-reasoning-pro`, `sonar-deep-research`

### Бот не отвечает на сообщения

1. Проверьте, что бот запущен и работает
2. Убедитесь, что токен бота корректный
3. Проверьте логи приложения на наличие ошибок
4. Убедитесь, что API ключ Perplexity действителен
5. Проверьте, что модель указана корректно (по умолчанию используется `sonar`)

## Лицензия

Это учебный проект.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
