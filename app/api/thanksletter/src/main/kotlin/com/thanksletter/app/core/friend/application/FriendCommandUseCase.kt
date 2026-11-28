package com.thanksletter.app.core.friend.application

import com.thanksletter.modules.auth.user.ThanksLetterUser

interface FriendCommandUseCase {
    fun deleteFriendByFriendUserSeq(
        tlUser: ThanksLetterUser,
        friendUserSeq: Long
    )
}
