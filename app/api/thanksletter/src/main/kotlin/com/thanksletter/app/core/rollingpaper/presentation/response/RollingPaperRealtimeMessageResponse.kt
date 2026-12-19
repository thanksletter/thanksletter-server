package com.thanksletter.app.core.rollingpaper.presentation.response

import com.fasterxml.jackson.databind.JsonNode

data class RollingPaperRealtimeMessageResponse(
    val userSeq: Long,
    val payload: JsonNode
)
