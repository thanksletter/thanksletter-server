package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.query.UserPreviewDto
import com.thanksletter.app.core.user.application.dto.query.UserProfileDto
import com.thanksletter.app.core.user.application.dto.query.UserProfileImageDto
import com.thanksletter.app.core.user.application.dto.query.UserSummaryDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.persistence.UserStatsQueryRepository
import com.thanksletter.app.core.user.persistence.dto.UserStatsDto
import com.thanksletter.domain.image.ImageType.USER_PROFILE
import com.thanksletter.domain.notification.NotificationType
import com.thanksletter.domain.user.ProfileImagePolicy.VIEW_URL_EXPIRATION
import com.thanksletter.domain.user.TermsCode
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.user.repository.UserBlockQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserTermsAgreementQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserQueryService(
    private val userQueryRepository: UserQueryRepository,
    private val userBlockQueryRepository: UserBlockQueryRepository,
    private val userSocialAccountQueryRepository: UserSocialAccountQueryRepository,
    private val userStatsQueryRepository: UserStatsQueryRepository,
    private val userTermsAgreementQueryRepository: UserTermsAgreementQueryRepository,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase
) : UserQueryUseCase {

    @Transactional(readOnly = true)
    override fun existsActiveUserByUserSeq(userSeq: Long): Boolean {
        return userQueryRepository.existsActiveByUserSeq(userSeq = userSeq)
    }

    @Transactional(readOnly = true)
    override fun findActiveUserSeqBySocialAccount(socialAccount: SocialAccount): Long? {
        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = socialAccount.providerCode(),
            providerSubject = socialAccount.subject
        )
        return user?.seq
    }

    @Transactional(readOnly = true)
    override fun findFriendListPublicByUserSeq(userSeq: Long): Boolean? {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return user?.friendListPublic
    }

    @Transactional(readOnly = true)
    override fun findInvitationAutoFriendByUserSeq(userSeq: Long): Boolean? {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return user?.invitationAutoFriend
    }

    @Transactional(readOnly = true)
    override fun isNotificationDisabledByUserSeqAndType(
        userSeq: Long,
        type: NotificationType
    ): Boolean {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return user?.isNotificationEnabled(type = type) == false
    }

    @Transactional(readOnly = true)
    override fun existsBlockByBlockerAndBlocked(
        blockerUserSeq: Long,
        blockedUserSeq: Long
    ): Boolean {
        return userBlockQueryRepository.existsActiveByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = blockerUserSeq,
            blockedUserSeq = blockedUserSeq
        )
    }

    @Transactional(readOnly = true)
    override fun findBlockedUserSeqsByBlockerUserSeq(blockerUserSeq: Long): Set<Long> {
        return userBlockQueryRepository.findActiveBlockedUserSeqsByBlockerUserSeq(blockerUserSeq = blockerUserSeq).toSet()
    }

    @Transactional(readOnly = true)
    override fun findNicknameByUserSeq(userSeq: Long): String? {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return user?.nickname
    }

    @Transactional(readOnly = true)
    override fun findNicknamesByUserSeqs(userSeqs: Collection<Long>): Map<Long, String> {
        val users = userQueryRepository.findActiveByUserSeqs(userSeqs = userSeqs)
        return users.associate { it.seq!! to it.nickname }
    }

    @Transactional(readOnly = true)
    override fun findSocialProfileImageUrlsByUserSeqs(userSeqs: List<Long>): Map<Long, String> {
        val userSocialAccounts = userSocialAccountQueryRepository.findActiveByUserSeqs(userSeqs = userSeqs)
        return userSocialAccounts.distinctBy { it.userSeq }
            .mapNotNull { userSocialAccount -> userSocialAccount.profileImageUrl?.let { userSocialAccount.userSeq to it } }
            .toMap()
    }

    @Transactional(readOnly = true)
    override fun findUserByUid(
        tlUser: ThanksLetterUser,
        uid: String
    ): UserSummaryDto {
        val user = userQueryRepository.findActiveByUid(uid = uid.uppercase())
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        val userSeq = user.seq!!
        val blockedByUser = userBlockQueryRepository.existsActiveByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = userSeq,
            blockedUserSeq = tlUser.userSeq
        )
        if (blockedByUser) {
            throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        }
        return UserSummaryDto(
            userSeq = userSeq,
            nickname = user.nickname
        )
    }

    @Transactional(readOnly = true)
    override fun existsAllCurrentTermsAgreementByUserSeq(userSeq: Long): Boolean {
        return isAllCurrentTermsAgreed(userSeq = userSeq)
    }

    @Transactional(readOnly = true)
    override fun findUserProfile(tlUser: ThanksLetterUser): UserProfileDto {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        val userSocialAccount = userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
        return UserProfileDto.of(
            user = user,
            userSocialAccount = userSocialAccount,
            termsAgreed = isAllCurrentTermsAgreed(userSeq = tlUser.userSeq)
        )
    }

    @Transactional(readOnly = true)
    override fun findUploadedProfileImageByUserSeq(userSeq: Long): UserProfileImageDto? {
        val image = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = userSeq
        ).firstOrNull() ?: return null
        val profileImageUrl = imageFileStorageService.createViewUrl(
            objectKey = image.objectKey,
            expiration = VIEW_URL_EXPIRATION
        )
        return UserProfileImageDto(
            fileId = image.fileId,
            profileImageUrl = profileImageUrl
        )
    }

    @Transactional(readOnly = true)
    override fun findUserPreviewByUserSeq(userSeq: Long): UserPreviewDto {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq)
            ?: return UserPreviewDto(
                nickname = null,
                profileImageUrl = null
            )
        val profileImageUrl = findUploadedProfileImageByUserSeq(userSeq = userSeq)?.profileImageUrl
            ?: userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = userSeq)?.profileImageUrl
        return UserPreviewDto(
            nickname = user.nickname,
            profileImageUrl = profileImageUrl
        )
    }

    @Transactional(readOnly = true)
    override fun findUserStats(tlUser: ThanksLetterUser): UserStatsDto {
        return userStatsQueryRepository.findByUserSeq(userSeq = tlUser.userSeq)
    }

    private fun isAllCurrentTermsAgreed(userSeq: Long): Boolean {
        val agreedVersionsByCode = userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = userSeq)
            .groupBy(
                keySelector = { userTermsAgreement -> userTermsAgreement.termsCode },
                valueTransform = { userTermsAgreement -> userTermsAgreement.termsVersion }
            )
            .mapValues { (_, termsVersions) -> termsVersions.toSet() }
        return TermsCode.isAllAgreed(agreedVersionsByCode = agreedVersionsByCode)
    }
}
