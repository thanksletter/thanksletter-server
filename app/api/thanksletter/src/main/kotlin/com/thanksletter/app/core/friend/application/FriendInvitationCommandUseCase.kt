package com.thanksletter.app.core.friend.application

import com.thanksletter.modules.auth.user.ThanksLetterUser

interface FriendInvitationCommandUseCase {
    fun issueFriendInvitation(tlUser: ThanksLetterUser): String
}
