package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.application.dto.query.FriendInvitationInviterDto

class FriendInvitationInviterResponse(
    val inviterUserSeq: Long,
    val nickname: String,
    val own: Boolean,
    val friend: Boolean
) {

    companion object {
        fun from(inviter: FriendInvitationInviterDto): FriendInvitationInviterResponse {
            return FriendInvitationInviterResponse(
                inviterUserSeq = inviter.inviterUserSeq,
                nickname = inviter.nickname,
                own = inviter.own,
                friend = inviter.friend
            )
        }
    }
}
