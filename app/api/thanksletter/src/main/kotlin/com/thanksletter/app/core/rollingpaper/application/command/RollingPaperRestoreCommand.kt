package com.thanksletter.app.core.rollingpaper.application.command

import java.time.Instant

data class RollingPaperRestoreCommand(
    val rollingPaperId: String,
    val restoredAt: Instant
)
