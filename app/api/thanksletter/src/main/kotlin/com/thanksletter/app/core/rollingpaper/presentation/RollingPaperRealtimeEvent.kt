package com.thanksletter.app.core.rollingpaper.presentation

data class RollingPaperRealtimeEvent(
    val type: RollingPaperRealtimeEventType,
    val instanceId: String,
    val rollingPaperId: String? = null,
    val connectionId: String? = null,
    val userSeq: Long? = null,
    val loginSessionId: String? = null,
    val message: String? = null
)
