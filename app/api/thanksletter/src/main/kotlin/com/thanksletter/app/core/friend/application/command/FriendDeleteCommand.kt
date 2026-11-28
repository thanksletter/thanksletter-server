package com.thanksletter.app.core.friend.application.command

import java.time.Instant

data class FriendDeleteCommand(
    val friendUserSeq: Long,
    val deletedAt: Instant
)
