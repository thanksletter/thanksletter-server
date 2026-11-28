package com.thanksletter.app.core.rollingpaper.application.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperLinkStatus

data class RollingPaperLinkStatusUpdateCommand(
    val rollingPaperId: String,
    val linkStatus: RollingPaperLinkStatus
)
