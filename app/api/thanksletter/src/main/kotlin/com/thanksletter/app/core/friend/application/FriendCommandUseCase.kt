package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendMemoUpdateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface FriendCommandUseCase {
    fun deleteFriend(
        tlUser: ThanksLetterUser,
        command: FriendDeleteCommand
    )

    fun updateFriendMemo(
        tlUser: ThanksLetterUser,
        command: FriendMemoUpdateCommand
    )

    fun deleteFriendMemoByFriendUserSeq(
        tlUser: ThanksLetterUser,
        friendUserSeq: Long
    )
}
