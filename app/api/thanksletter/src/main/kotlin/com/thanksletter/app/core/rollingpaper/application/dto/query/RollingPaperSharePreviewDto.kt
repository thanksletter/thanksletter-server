package com.thanksletter.app.core.rollingpaper.application.dto.query

data class RollingPaperSharePreviewDto(
    val rollingPaperId: String,
    val title: String,
    val ownerUserSeq: Long,
    val ownerNickname: String,
    val memberCount: Long,
    val member: Boolean,
    val passwordRequired: Boolean
)
