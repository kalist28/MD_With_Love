package ru.kalistratov.dev.mdwl.config

enum class ResponseMode(val id: String) {
    JSON("json"),
    DIALOG("dialog");

    companion object {
        fun fromId(id: String?): ResponseMode {
            return values().firstOrNull { it.id == id } ?: JSON
        }
    }
}
