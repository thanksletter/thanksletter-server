package com.thanksletter.app.core.friend.application.command

import java.time.Instant

data class FriendInvitationAcceptCommand(
    val token: String,
    val requestedAt: Instant
)
