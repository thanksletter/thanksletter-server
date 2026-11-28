package com.thanksletter.app.core.friend.persistence.dto

import java.time.LocalDateTime

data class FriendSummaryDto(
    val friendSeq: Long,
    val friendUserSeq: Long,
    val nickname: String?,
    val friendedAt: LocalDateTime
)
