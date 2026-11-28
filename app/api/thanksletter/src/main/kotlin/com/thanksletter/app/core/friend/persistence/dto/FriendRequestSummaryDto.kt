package com.thanksletter.app.core.friend.persistence.dto

data class FriendRequestSummaryDto(
    val friendRequestSeq: Long,
    val userSeq: Long,
    val nickname: String?
)
