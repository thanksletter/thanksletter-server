package com.thanksletter.app.core.rollingpaper.persistence.dto

data class RollingPaperInvitationSummaryDto(
    val invitationSeq: Long,
    val rollingPaperId: String,
    val title: String,
    val inviterUserSeq: Long,
    val inviterNickname: String,
    val memberCount: Long
)
