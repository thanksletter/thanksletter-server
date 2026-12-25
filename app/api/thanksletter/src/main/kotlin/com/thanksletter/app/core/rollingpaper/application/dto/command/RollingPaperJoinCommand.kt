package com.thanksletter.app.core.rollingpaper.application.dto.command

import java.time.Instant

data class RollingPaperJoinCommand(
    val shareToken: String,
    val password: String?,
    val joinedAt: Instant
)
