package com.thanksletter.app.core.friend.application.dto.command

import java.time.Instant

data class FriendInvitationAcceptCommand(
    val token: String,
    val requestedAt: Instant
)
