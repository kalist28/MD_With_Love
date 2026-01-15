package ru.kalistratov.dev.mdwl.perplexity

import kotlinx.serialization.json.JsonElement

/**
 * Metadata, доступные в финальных чанках streaming-ответа.
 */
data class PerplexityStreamMetadata(
    val searchResults: JsonElement? = null,
    val usage: JsonElement? = null
)

/**
 * События streaming-ответа Perplexity.
 */
sealed interface PerplexityStreamEvent {
    data class ContentChunk(val content: String) : PerplexityStreamEvent

    data class Metadata(val metadata: PerplexityStreamMetadata) : PerplexityStreamEvent

    data object Done : PerplexityStreamEvent
}
