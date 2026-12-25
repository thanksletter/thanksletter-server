package com.thanksletter.app.core.rollingpaper.application.dto.command

data class RollingPaperInvitationCreateCommand(
    val rollingPaperId: String,
    val inviteeUserSeq: Long
)
