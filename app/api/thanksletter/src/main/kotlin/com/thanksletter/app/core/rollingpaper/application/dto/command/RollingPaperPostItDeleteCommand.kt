package com.thanksletter.app.core.rollingpaper.application.dto.command

import java.time.Instant

data class RollingPaperPostItDeleteCommand(
    val postItId: String,
    val deletedAt: Instant
)
