package com.thanksletter.app.core.rollingpaper.application.command

data class RollingPaperInvitationCreateCommand(
    val rollingPaperId: String,
    val inviteeUserSeq: Long
)
