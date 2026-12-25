package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.dto.query.UserPreviewDto
import com.thanksletter.app.core.user.application.dto.query.UserProfileDto
import com.thanksletter.app.core.user.application.dto.query.UserProfileImageDto
import com.thanksletter.app.core.user.application.dto.query.UserSummaryDto
import com.thanksletter.app.core.user.persistence.dto.UserStatsDto
import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface UserQueryUseCase {
    fun existsActiveUserByUserSeq(userSeq: Long): Boolean

    fun findActiveUserSeqBySocialAccount(socialAccount: SocialAccount): Long?

    fun findFriendListPublicByUserSeq(userSeq: Long): Boolean?

    fun findInvitationAutoFriendByUserSeq(userSeq: Long): Boolean?

    fun isNotificationDisabledByUserSeqAndType(
        userSeq: Long,
        type: NotificationType
    ): Boolean

    fun existsBlockByBlockerAndBlocked(
        blockerUserSeq: Long,
        blockedUserSeq: Long
    ): Boolean

    fun findBlockedUserSeqsByBlockerUserSeq(blockerUserSeq: Long): Set<Long>

    fun findNicknameByUserSeq(userSeq: Long): String?

    fun findNicknamesByUserSeqs(userSeqs: Collection<Long>): Map<Long, String>

    fun findSocialProfileImageUrlsByUserSeqs(userSeqs: List<Long>): Map<Long, String>

    fun existsAllCurrentTermsAgreementByUserSeq(userSeq: Long): Boolean

    fun findUserProfile(tlUser: ThanksLetterUser): UserProfileDto

    fun findUploadedProfileImageByUserSeq(userSeq: Long): UserProfileImageDto?

    fun findUserPreviewByUserSeq(userSeq: Long): UserPreviewDto

    fun findUserStats(tlUser: ThanksLetterUser): UserStatsDto

    fun findUserByUid(
        tlUser: ThanksLetterUser,
        uid: String
    ): UserSummaryDto
}
