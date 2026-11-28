package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.application.dto.FriendSummariesDto
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface FriendQueryUseCase {
    fun findFriendSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Long?,
        size: Int
    ): FriendSummariesDto
}
