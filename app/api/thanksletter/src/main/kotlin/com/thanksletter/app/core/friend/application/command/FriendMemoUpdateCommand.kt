package com.thanksletter.app.core.friend.application.command

data class FriendMemoUpdateCommand(
    val friendUserSeq: Long,
    val memo: String
)
