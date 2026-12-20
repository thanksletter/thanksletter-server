package com.thanksletter.domain.notification

enum class NotificationType(val configurable: Boolean) {
    FRIEND_REQUEST_RECEIVED(configurable = true),
    FRIEND_ADDED(configurable = false),
    NOTE_RECEIVED(configurable = true),
    POST_IT_RECEIVED(configurable = true),
    ROLLING_PAPER_INVITED(configurable = false);

    companion object {
        fun findConfigurableByName(name: String?): NotificationType? {
            return entries.find { it.configurable && it.name == name }
        }
    }
}
