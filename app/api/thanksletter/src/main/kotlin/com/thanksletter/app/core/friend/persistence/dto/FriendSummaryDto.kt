package com.thanksletter.app.core.friend.persistence.dto

data class FriendSummaryDto(
    val friendSeq: Long,
    val userSeq: Long,
    val nickname: String?
)
