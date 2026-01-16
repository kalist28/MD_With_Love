@file:OptIn(ExperimentalLayoutApi::class)

package ru.kalistratov.dev.mdwl.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.kalistratov.dev.mdwl.perplexity.ExpertAnswer
import ru.kalistratov.dev.mdwl.perplexity.PerplexityResponse
import ru.kalistratov.dev.mdwl.platform.openUrl

/**
 * Компонент для отображения структурированного ответа от Perplexity API.
 * 
 * Основной ответ отображается сразу, остальные поля в раскрывающихся блоках.
 */
@Composable
fun PerplexityResponseBubble(
    response: PerplexityResponse,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Основной ответ - всегда виден
                Text(
                    text = response.answer,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                
                // Кнопка для раскрытия/сворачивания дополнительной информации
                if (hasAdditionalInfo(response)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { isExpanded = !isExpanded }
                        ) {
                            Text(
                                text = if (isExpanded) "Скрыть детали ▲" else "Показать детали ▼",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                
                // Раскрывающиеся блоки с дополнительной информацией
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Запрос пользователя
                        if (response.query.isNotEmpty()) {
                            InfoSection(
                                title = "Запрос",
                                content = response.query
                            )
                        }
                        
                        // Ответы экспертов
                        if (response.experts.isNotEmpty()) {
                            ExpertsSection(experts = response.experts)
                        }

                        // Дополнительные данные
                        if (response.data.isNotEmpty()) {
                            InfoSection(
                                title = "Дополнительные данные",
                                items = response.data
                            )
                        }
                        
                        // Теги
                        if (response.tags.isNotEmpty()) {
                            TagsSection(tags = response.tags)
                        }
                        
                        // Источники
                        if (response.sources.isNotEmpty()) {
                            SourcesSection(sources = response.sources)
                        }
                        
                        // Категория и время
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (response.category.isNotEmpty()) {
                                InfoChip(
                                    label = "Категория",
                                    value = response.category
                                )
                            }
                            if (response.timestamp.isNotEmpty()) {
                                InfoChip(
                                    label = "Время",
                                    value = formatTimestamp(response.timestamp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Проверяет, есть ли дополнительная информация для отображения.
 */
private fun hasAdditionalInfo(response: PerplexityResponse): Boolean {
    return response.query.isNotEmpty() ||
            response.experts.isNotEmpty() ||
            response.data.isNotEmpty() ||
            response.tags.isNotEmpty() ||
            response.sources.isNotEmpty() ||
            response.category.isNotEmpty() ||
            response.timestamp.isNotEmpty()
}

/**
 * Секция с информацией (заголовок и содержимое).
 */
@Composable
private fun InfoSection(
    title: String,
    content: String? = null,
    items: List<String>? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        
        when {
            content != null -> {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items != null -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "• ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Чип с информацией (метка и значение).
 */
@Composable
private fun InfoChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/**
 * Секция с тегами в виде чипсов.
 */
@Composable
private fun TagsSection(
    tags: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Теги",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tags.forEach { tag ->
                AssistChip(
                    onClick = { },
                    label = { Text(tag) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
        }
    }
}

/**
 * Секция с ответами экспертов.
 */
@Composable
private fun ExpertsSection(
    experts: List<ExpertAnswer>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Ответы экспертов",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            experts.forEach { expert ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = expert.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = expert.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

/**
 * Секция с источниками (кликабельные ссылки).
 */
@Composable
private fun SourcesSection(
    sources: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Источники",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            sources.forEach { source ->
                ClickableSource(source = source)
            }
        }
    }
}

/**
 * Кликабельный источник (ссылка).
 */
@Composable
private fun ClickableSource(
    source: String,
    modifier: Modifier = Modifier
) {
    val url = normalizeUrl(source)
    
    TextButton(
        onClick = { openUrl(url) },
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "• ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = source,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Нормализует URL, добавляя https:// если отсутствует протокол.
 */
private fun normalizeUrl(url: String): String {
    return if (url.startsWith("http://") || url.startsWith("https://")) {
        url
    } else {
        "https://$url"
    }
}


/**
 * Форматирует timestamp для отображения.
 */
private fun formatTimestamp(timestamp: String): String {
    return try {
        // Пытаемся распарсить ISO 8601 формат и преобразовать в читаемый вид
        // Для простоты возвращаем исходную строку, можно улучшить парсинг
        if (timestamp.contains("T")) {
            val datePart = timestamp.substringBefore("T")
            val timePart = timestamp.substringAfter("T").substringBefore("Z")
            "$datePart $timePart"
        } else {
            timestamp
        }
    } catch (e: Exception) {
        timestamp
    }
}

