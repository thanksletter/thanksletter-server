package com.thanksletter.app.core.friend.application.command

import java.time.Instant

data class FriendRequestCreateCommand(
    val receiverUserSeq: Long,
    val requestedAt: Instant
)
