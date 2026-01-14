package ru.kalistratov.dev.mdwl.perplexity

/**
 * Фабрика для создания экземпляра IPerplexityAPIService.
 * 
 * Создает платформо-независимую реализацию интерфейса IPerplexityAPIService.
 */
fun createPerplexityAPIService(): IPerplexityAPIService = PerplexityAPIService()
