package com.thanksletter.storage.memory.core.rollingpaper

interface RollingPaperCursorEventRepository {
    fun publish(event: String)

    fun subscribe(listener: (String) -> Unit)
}
