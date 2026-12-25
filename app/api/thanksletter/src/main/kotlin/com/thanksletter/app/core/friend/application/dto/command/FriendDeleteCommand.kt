package com.thanksletter.app.core.friend.application.dto.command

import java.time.Instant

data class FriendDeleteCommand(
    val friendUserSeq: Long,
    val deletedAt: Instant
)
