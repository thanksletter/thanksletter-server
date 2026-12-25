package com.thanksletter.app.core.rollingpaper.application.dto.command

data class RollingPaperPostItLayoutUpdateCommand(
    val postItId: String,
    val positionX: Int,
    val positionY: Int,
    val rotation: Short
)
