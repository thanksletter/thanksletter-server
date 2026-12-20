package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.application.dto.FriendInvitationInviterDto
import com.thanksletter.app.core.friend.application.dto.FriendInvitationPreviewDto
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface FriendInvitationQueryUseCase {
    fun findInviterUserSeqByToken(
        tlUser: ThanksLetterUser,
        token: String
    ): Long

    fun findFriendInvitationInviter(
        tlUser: ThanksLetterUser,
        token: String
    ): FriendInvitationInviterDto

    fun findFriendInvitationPreview(token: String): FriendInvitationPreviewDto
}
