package com.thanksletter.app.core.rollingpaper.application.command

data class RollingPaperPostItLayoutUpdateCommand(
    val postItId: String,
    val positionX: Int,
    val positionY: Int,
    val rotation: Short
)
