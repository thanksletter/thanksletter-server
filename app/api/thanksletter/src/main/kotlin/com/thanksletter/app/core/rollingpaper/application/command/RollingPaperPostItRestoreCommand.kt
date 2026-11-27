package com.thanksletter.app.core.rollingpaper.application.command

import java.time.Instant

data class RollingPaperPostItRestoreCommand(
    val postItId: String,
    val restoredAt: Instant
)
