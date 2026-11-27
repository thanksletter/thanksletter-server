package com.thanksletter.app.core.rollingpaper.application.command

import java.time.Instant

data class RollingPaperDeleteCommand(
    val userSeq: Long,
    val rollingPaperId: String,
    val deletedAt: Instant
)
