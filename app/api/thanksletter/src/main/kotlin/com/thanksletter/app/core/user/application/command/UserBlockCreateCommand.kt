package com.thanksletter.app.core.user.application.command

import java.time.Instant

data class UserBlockCreateCommand(
    val blockedUserSeq: Long,
    val blockedAt: Instant
)
