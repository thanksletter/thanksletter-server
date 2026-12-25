package com.thanksletter.app.core.friend.application.dto.query

data class FriendInvitationInviterDto(
    val inviterUserSeq: Long,
    val nickname: String,
    val own: Boolean,
    val friend: Boolean
)
