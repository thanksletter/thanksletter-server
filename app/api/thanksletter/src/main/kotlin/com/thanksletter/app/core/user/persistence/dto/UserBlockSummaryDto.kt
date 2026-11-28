package com.thanksletter.app.core.user.persistence.dto

data class UserBlockSummaryDto(
    val userBlockSeq: Long,
    val userSeq: Long,
    val nickname: String?
)
