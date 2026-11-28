package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface FriendRequestCommandUseCase {
    fun createFriendRequest(
        tlUser: ThanksLetterUser,
        command: FriendRequestCreateCommand
    ): FriendRequestResult

    fun acceptFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    )

    fun declinePendingFriendRequestsByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long
    )

    fun declineFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    )
}
