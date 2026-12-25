package com.thanksletter.app.core.rollingpaper.application.dto.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern

data class RollingPaperUpdateCommand(
    val rollingPaperId: String,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern
)
