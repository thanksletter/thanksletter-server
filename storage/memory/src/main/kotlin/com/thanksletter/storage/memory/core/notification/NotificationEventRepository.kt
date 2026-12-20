package com.thanksletter.storage.memory.core.notification

interface NotificationEventRepository {
    fun publish(event: String)

    fun subscribe(listener: (String) -> Unit)
}
