package com.thanksletter.storage.memory.core.rollingpaper

interface RollingPaperRealtimeEventRepository {
    fun publish(event: String)

    fun subscribe(listener: (String) -> Unit)
}
