package ru.kalistratov.dev.mdwl.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.kalistratov.dev.mdwl.viewmodel.ChatMessage

/**
 * Компонент для отображения сообщения в чате
 */
@Composable
fun MessageBubble(
    message: ChatMessage,
    onQuestionOptionSelected: ((String, ru.kalistratov.dev.mdwl.perplexity.QuestionOption) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Если есть интерактивный вопрос, используем QuestionCard
    if (!message.isUser && message.interactiveQuestion != null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            QuestionCard(
                question = message.interactiveQuestion,
                selectedOption = message.selectedOption,
                onOptionSelected = { option ->
                    onQuestionOptionSelected?.invoke(message.id, option)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }
    
    // Если есть структурированный ответ от Perplexity, используем специальный компонент
    if (!message.isUser && message.perplexityResponse != null) {
        PerplexityResponseBubble(
            response = message.perplexityResponse,
            modifier = modifier
        )
        return
    }
    
    // Обычное отображение текстового сообщения
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (message.isUser) 16.dp else 4.dp,
                        bottomEnd = if (message.isUser) 4.dp else 16.dp
                    )
                )
                .background(
                    if (message.isUser) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 280.dp),
            contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = if (message.isUser) TextAlign.End else TextAlign.Start
            )
        }
    }
}

