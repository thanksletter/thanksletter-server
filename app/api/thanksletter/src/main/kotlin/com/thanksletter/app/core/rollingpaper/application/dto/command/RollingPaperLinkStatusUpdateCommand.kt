package com.thanksletter.app.core.rollingpaper.application.dto.command

import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus

data class RollingPaperLinkStatusUpdateCommand(
    val rollingPaperId: String,
    val linkStatus: RollingPaperLinkStatus
)
