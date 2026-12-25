package com.thanksletter.app.core.rollingpaper.application.dto.query

data class RollingPaperMemberDto(
    val userSeq: Long,
    val nickname: String,
    val owner: Boolean
)
