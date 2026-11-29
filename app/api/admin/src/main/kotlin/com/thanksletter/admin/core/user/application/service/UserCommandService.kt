package com.thanksletter.admin.core.user.application.service

import com.thanksletter.admin.core.user.application.command.SocialProfileUpdateCommand
import com.thanksletter.admin.core.user.application.command.UserCreateCommand
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.admin.core.user.exception.UserTypeException
import com.thanksletter.storage.rdb.core.user.repository.UserCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserCommandService(
    private val userCommandRepository: UserCommandRepository,
    private val userSocialAccountCommandRepository: UserSocialAccountCommandRepository,
    private val userSocialAccountQueryRepository: UserSocialAccountQueryRepository
) {

    @Transactional
    fun createUser(command: UserCreateCommand): Long {
        val nickname = command.socialProfile.nickname
        if (nickname.isNullOrBlank()) {
            throw UserTypeException.from(codeAndMessage = SOCIAL_NICKNAME_REQUIRED)
        }
        val user = userCommandRepository.save(user = command.toUserEntity(nickname = nickname))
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
}
