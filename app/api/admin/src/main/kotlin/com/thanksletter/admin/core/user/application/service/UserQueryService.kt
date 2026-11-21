package com.thanksletter.admin.core.user.application.service

import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserQueryService(private val userQueryRepository: UserQueryRepository) {

    @Transactional(readOnly = true)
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
