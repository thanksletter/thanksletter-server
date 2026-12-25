package com.thanksletter.app.core.friend.application.dto.command

data class FriendMemoUpdateCommand(
    val friendUserSeq: Long,
    val memo: String
)
