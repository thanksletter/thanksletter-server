package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.dto.UserProfileDto
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface UserQueryUseCase {
    fun existsActiveUserByUserSeq(userSeq: Long): Boolean

    fun findActiveUserSeqBySocialAccount(socialAccount: SocialAccount): Long?

    fun existsDeletedUserBySocialAccount(socialAccount: SocialAccount): Boolean

    fun findFriendListPublicByUserSeq(userSeq: Long): Boolean?

    fun existsBlockBySourceAndTarget(
        source: Long,
        target: Long
    ): Boolean

    fun findNicknameByUserSeq(userSeq: Long): String?

    fun findUserProfile(tlUser: ThanksLetterUser): UserProfileDto
}
