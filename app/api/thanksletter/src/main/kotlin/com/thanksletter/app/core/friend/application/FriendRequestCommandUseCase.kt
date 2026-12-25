package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.application.dto.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface FriendRequestCommandUseCase {
    fun createFriendRequest(
        tlUser: ThanksLetterUser,
        command: FriendRequestCreateCommand
    ): FriendRequestResult

    fun createFriendByInvitation(
        tlUser: ThanksLetterUser,
        inviterUserSeq: Long,
        requestedAt: Instant
    ): FriendRequestResult

    fun createFriendByShareLink(
        tlUser: ThanksLetterUser,
        ownerUserSeq: Long
    ): Boolean

    fun createFriendDirectly(
        tlUser: ThanksLetterUser,
        targetUserSeq: Long
    )

    fun acceptFriendRequest(
        tlUser: ThanksLetterUser,
        requesterUserSeq: Long,
        friendRequestSeq: Long
    )

    fun declineFriendRequest(
        tlUser: ThanksLetterUser,
        requesterUserSeq: Long,
        friendRequestSeq: Long
    )
}
