package com.thanksletter.app.core.rollingpaper.application.command

data class RollingPaperJoinCommand(
    val shareToken: String,
    val password: String?
)
