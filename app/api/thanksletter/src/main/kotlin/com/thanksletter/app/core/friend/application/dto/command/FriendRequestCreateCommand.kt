package com.thanksletter.app.core.friend.application.dto.command

import java.time.Instant

data class FriendRequestCreateCommand(
    val receiverUserSeq: Long,
    val requestedAt: Instant
)
