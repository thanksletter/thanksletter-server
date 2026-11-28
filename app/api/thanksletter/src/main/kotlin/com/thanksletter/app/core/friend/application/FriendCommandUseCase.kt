package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface FriendCommandUseCase {
    fun deleteFriendsByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long,
        deletedAt: Instant
    )

    fun deleteFriend(
        tlUser: ThanksLetterUser,
        command: FriendDeleteCommand
    )
}
