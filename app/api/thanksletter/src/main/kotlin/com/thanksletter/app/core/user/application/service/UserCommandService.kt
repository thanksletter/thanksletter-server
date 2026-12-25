package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.PersonalRollingPaperCreateCommand
import com.thanksletter.app.core.user.application.RandomNicknameGenerator
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserNicknameUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserNotificationUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserPaperGuideUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserStatusMessageUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_AGREED_TERMS_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_UID_GENERATION_FAILED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.image.ImageType.USER_PROFILE
import com.thanksletter.domain.user.NicknameShortener
import com.thanksletter.domain.user.UserUidGenerator
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity.Companion.NICKNAME_MAX_LENGTH
import com.thanksletter.storage.rdb.core.user.repository.UserCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserTermsAgreementCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserTermsAgreementQueryRepository
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Isolation.READ_COMMITTED
import org.springframework.transaction.annotation.Transactional

@Service
class UserCommandService(
    private val userCommandRepository: UserCommandRepository,
    private val userQueryRepository: UserQueryRepository,
    private val userSocialAccountCommandRepository: UserSocialAccountCommandRepository,
    private val userSocialAccountQueryRepository: UserSocialAccountQueryRepository,
    private val userTermsAgreementCommandRepository: UserTermsAgreementCommandRepository,
    private val userTermsAgreementQueryRepository: UserTermsAgreementQueryRepository,
    private val imageCommandService: ImageCommandUseCase,
    private val rollingPaperCommandService: RollingPaperCommandUseCase
) : UserCommandUseCase {

    companion object {
        private const val USER_CREATE_TIMEOUT_SECONDS = 3
    }

    @Transactional(timeout = USER_CREATE_TIMEOUT_SECONDS)
    @DistributedLock(
        name = "social-account",
        keys = ["providerCode", "providerSubject"],
        waitTime = 3
    )
    override fun createUserIfAbsent(command: UserCreateCommand): Long {
        val existingUser = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = command.providerCode(),
            providerSubject = command.providerSubject()
        )
        if (existingUser != null) {
            return existingUser.seq!!
        }
        val nickname = command.nickname()
        if (nickname.isNullOrBlank()) {
            throw UserTypeException.from(codeAndMessage = SOCIAL_NICKNAME_REQUIRED)
        }
        val shortenedNickname = NicknameShortener.shorten(
            nickname = nickname,
            maxLength = NICKNAME_MAX_LENGTH
        )
        val user = userCommandRepository.save(
            user = command.toUserEntity(
                uid = generateUniqueUid(createdAt = command.createdAt),
                nickname = shortenedNickname
            )
        )
        val userSeq = user.seq!!
        userSocialAccountCommandRepository.save(userSocialAccount = command.toUserSocialAccountEntity(userSeq = userSeq))
        return userSeq
    }

    @Transactional
    override fun updateSocialProfile(command: SocialProfileUpdateCommand) {
        val userSocialAccount = userSocialAccountQueryRepository.findActiveByProviderAndProviderSubject(
            provider = command.providerCode(),
            providerSubject = command.providerSubject()
        ) ?: return
        command.updateProfileOf(userSocialAccount = userSocialAccount)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun replaceRandomNickname(
        userSeq: Long,
        nickname: String
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq) ?: return
        if (!RandomNicknameGenerator.isRandomNickname(nickname = user.nickname)) {
            return
        }
        val shortenedNickname = NicknameShortener.shorten(
            nickname = nickname,
            maxLength = NICKNAME_MAX_LENGTH
        )
        user.updateNickname(nickname = shortenedNickname)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun updateFriendListVisibility(
        tlUser: ThanksLetterUser,
        command: UserFriendListVisibilityUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        user.updateFriendListPublic(friendListPublic = command.friendListPublic)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun updateInvitationAutoFriend(
        tlUser: ThanksLetterUser,
        command: UserInvitationAutoFriendUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        user.updateInvitationAutoFriend(invitationAutoFriend = command.invitationAutoFriend)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun updateNotification(
        tlUser: ThanksLetterUser,
        command: UserNotificationUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        user.updateNotificationEnabled(
            type = command.type,
            enabled = command.enabled
        )
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun updatePaperGuide(
        tlUser: ThanksLetterUser,
        command: UserPaperGuideUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        user.markPaperGuideSeen(guide = command.guide)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun updateNickname(
        tlUser: ThanksLetterUser,
        command: UserNicknameUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        if (command.nickname != user.nickname && RandomNicknameGenerator.isRandomNickname(nickname = command.nickname)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "자동 생성 닉네임 형식은 사용할 수 없습니다."
            )
        }
        user.updateNickname(nickname = command.nickname)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun updateStatusMessage(
        tlUser: ThanksLetterUser,
        command: UserStatusMessageUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        user.updateStatusMessage(statusMessage = command.statusMessage)
    }

    @Transactional(isolation = READ_COMMITTED)
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun updateProfileImage(
        tlUser: ThanksLetterUser,
        command: ProfileImageUpdateCommand
    ) {
        validateActiveUser(userSeq = tlUser.userSeq)
        deleteProfileImageByUserSeq(userSeq = tlUser.userSeq)
        val imageAttachCommand = ImageAttachCommand(
            imageType = USER_PROFILE,
            targetSeq = tlUser.userSeq,
            fileIds = listOf(command.fileId)
        )
        imageCommandService.attachImages(
            userSeq = tlUser.userSeq,
            command = imageAttachCommand
        )
    }

    @Transactional(isolation = READ_COMMITTED)
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun deleteProfileImage(tlUser: ThanksLetterUser) {
        validateActiveUser(userSeq = tlUser.userSeq)
        deleteProfileImageByUserSeq(userSeq = tlUser.userSeq)
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-create",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun agreeTerms(
        tlUser: ThanksLetterUser,
        command: UserTermsAgreementCreateCommand
    ) {
        if (!userQueryRepository.existsActiveByUserSeq(userSeq = tlUser.userSeq)) {
            throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        }
        val agreedVersionsByCode = userTermsAgreementQueryRepository.findAllByUserSeq(userSeq = tlUser.userSeq)
            .groupBy(
                keySelector = { userTermsAgreement -> userTermsAgreement.termsCode },
                valueTransform = { userTermsAgreement -> userTermsAgreement.termsVersion }
            )
            .mapValues { (_, termsVersions) -> termsVersions.toSet() }
        val userTermsAgreements = command.toEntities(
            userSeq = tlUser.userSeq,
            agreedVersionsByCode = agreedVersionsByCode
        )
        userTermsAgreementCommandRepository.saveAll(userTermsAgreements = userTermsAgreements)
        val personalRollingPaperCreateCommand = PersonalRollingPaperCreateCommand(userSeq = tlUser.userSeq)
        rollingPaperCommandService.createPersonalRollingPaperIfAbsent(command = personalRollingPaperCreateCommand)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun cancelSignUp(tlUser: ThanksLetterUser) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq) ?: return
        if (userTermsAgreementQueryRepository.existsByUserSeq(userSeq = tlUser.userSeq)) {
            throw UserTypeException.from(codeAndMessage = ALREADY_AGREED_TERMS_USER)
        }
        userSocialAccountCommandRepository.deleteAllByUserSeq(userSeq = tlUser.userSeq)
        deleteProfileImageByUserSeq(userSeq = tlUser.userSeq)
        userCommandRepository.delete(user = user)
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun withdrawUser(tlUser: ThanksLetterUser) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq) ?: return
        user.withdraw()
        userSocialAccountQueryRepository.findActiveByUserSeqs(userSeqs = listOf(tlUser.userSeq))
            .forEach { userSocialAccount -> userSocialAccount.delete() }
    }

    private fun validateActiveUser(userSeq: Long) {
        if (!userQueryRepository.existsActiveByUserSeq(userSeq = userSeq)) {
            throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        }
    }

    private fun deleteProfileImageByUserSeq(userSeq: Long) {
        imageCommandService.deleteImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = userSeq
        )
    }

    private fun generateUniqueUid(createdAt: Instant): String {
        return UserUidGenerator.generateUnique(createdAt = createdAt) { uid -> userQueryRepository.existsByUid(uid = uid) }
            ?: throw UserTypeException.from(codeAndMessage = USER_UID_GENERATION_FAILED)
    }
}
