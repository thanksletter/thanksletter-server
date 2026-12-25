package com.thanksletter.admin.core.user.application.service

import com.thanksletter.admin.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.admin.core.user.application.dto.command.UserCreateCommand
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.USER_UID_GENERATION_FAILED
import com.thanksletter.admin.core.user.exception.UserTypeException
import com.thanksletter.domain.user.NicknameShortener
import com.thanksletter.domain.user.UserUidGenerator
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity.Companion.NICKNAME_MAX_LENGTH
import com.thanksletter.storage.rdb.core.user.repository.UserCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserCommandService(
    private val userCommandRepository: UserCommandRepository,
    private val userQueryRepository: UserQueryRepository,
    private val userSocialAccountCommandRepository: UserSocialAccountCommandRepository,
    private val userSocialAccountQueryRepository: UserSocialAccountQueryRepository
) {

    @Transactional
    @DistributedLock(
        name = "social-account",
        keys = ["providerCode", "providerSubject"],
        waitTime = 3
    )
    fun createUserIfAbsent(command: UserCreateCommand): Long {
        val existingUser = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = command.socialAccount.providerCode(),
            providerSubject = command.socialAccount.subject
        )
        if (existingUser != null) {
            return existingUser.seq!!
        }
        val nickname = command.socialProfile.nickname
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
    fun updateSocialProfile(command: SocialProfileUpdateCommand) {
        val userSocialAccount = userSocialAccountQueryRepository.findActiveByProviderAndProviderSubject(
            provider = command.providerCode(),
            providerSubject = command.providerSubject()
        ) ?: return
        command.updateProfileOf(userSocialAccount = userSocialAccount)
    }

    private fun generateUniqueUid(createdAt: Instant): String {
        return UserUidGenerator.generateUnique(createdAt = createdAt) { uid -> userQueryRepository.existsByUid(uid = uid) }
            ?: throw UserTypeException.from(codeAndMessage = USER_UID_GENERATION_FAILED)
    }
}
