package ru.kalistratov.dev.mdwl.config

enum class SystemPromptMode(val id: String) {
    SIMPLE("simple"),
    STEP_BY_STEP("step_by_step"),
    DEFAULT("default");

    companion object {
        fun fromId(id: String?): SystemPromptMode {
            return values().firstOrNull { it.id == id } ?: DEFAULT
        }
    }
}
