package com.thanksletter.admin.core.user.application.service

import com.thanksletter.admin.core.user.application.command.SocialProfileUpdateCommand
import com.thanksletter.admin.core.user.application.command.UserCreateCommand
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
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

    companion object {
        private const val USER_CREATION_TIMEOUT_SECONDS = 3
    }

    @Transactional(timeout = USER_CREATION_TIMEOUT_SECONDS)
    fun createUser(command: UserCreateCommand): Long {
        val user = userCommandRepository.save(user = UserJpaEntity())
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
