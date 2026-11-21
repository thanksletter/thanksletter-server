package com.thanksletter.admin.core.user.application.service

import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserQueryService(
    private val userQueryRepository: UserQueryRepository
) {

    companion object {
        private const val USER_LOOKUP_TIMEOUT_SECONDS = 1
    }

    @Transactional(
        readOnly = true,
        timeout = USER_LOOKUP_TIMEOUT_SECONDS
    )
    fun findActiveUserSeqBySocialAccount(socialAccount: SocialAccount): Long? {
        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = socialAccount.providerCode(),
            providerSubject = socialAccount.subject
        )
        return user?.seq
    }

    @Transactional(readOnly = true)
    fun existsDeletedUserBySocialAccount(socialAccount: SocialAccount): Boolean {
        val exists = userQueryRepository.existsDeletedByProviderAndProviderSubject(
            provider = socialAccount.providerCode(),
            providerSubject = socialAccount.subject
        )
        return exists
    }
}
