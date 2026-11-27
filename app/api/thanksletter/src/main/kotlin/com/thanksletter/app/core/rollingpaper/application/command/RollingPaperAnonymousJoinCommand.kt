package com.thanksletter.app.core.rollingpaper.application.command

data class RollingPaperAnonymousJoinCommand(
    val rollingPaperId: String,
    val anonymousKey: String?,
    val password: String?,
    val clientIp: String
)
