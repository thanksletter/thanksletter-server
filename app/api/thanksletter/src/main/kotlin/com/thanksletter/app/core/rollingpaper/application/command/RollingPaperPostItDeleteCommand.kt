package com.thanksletter.app.core.rollingpaper.application.command

import java.time.Instant

data class RollingPaperPostItDeleteCommand(
    val userSeq: Long,
    val postItId: String,
    val deletedAt: Instant
)
