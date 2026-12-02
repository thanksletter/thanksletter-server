package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.storage.rdb.core.user.repository.UserBlockQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserQueryService(
    private val userQueryRepository: UserQueryRepository,
    private val userBlockQueryRepository: UserBlockQueryRepository
) : UserQueryUseCase {

    companion object {
        private const val USER_LOOKUP_TIMEOUT_SECONDS = 1
    }

    @Transactional(readOnly = true)
    override fun existsActiveUserByUserSeq(userSeq: Long): Boolean {
        return userQueryRepository.existsActiveByUserSeq(userSeq = userSeq)
    }

    @Transactional(
        readOnly = true,
        timeout = USER_LOOKUP_TIMEOUT_SECONDS
    )
    override fun findActiveUserSeqBySocialAccount(socialAccount: SocialAccount): Long? {
        val user = userQueryRepository.findActiveByProviderAndProviderSubject(
            provider = socialAccount.providerCode(),
            providerSubject = socialAccount.subject
        )
        return user?.seq
    }

    @Transactional(readOnly = true)
    override fun existsDeletedUserBySocialAccount(socialAccount: SocialAccount): Boolean {
        return userQueryRepository.existsDeletedByProviderAndProviderSubject(
            provider = socialAccount.providerCode(),
            providerSubject = socialAccount.subject
        )
    }

    @Transactional(readOnly = true)
    override fun findFriendListPublicByUserSeq(userSeq: Long): Boolean? {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return user?.friendListPublic
    }

    @Transactional(readOnly = true)
    override fun existsBlockBySourceAndTarget(
        source: Long,
        target: Long
    ): Boolean {
        return userBlockQueryRepository.existsActiveBySourceAndTarget(
            source = source,
            target = target
        )
    }

    @Transactional(readOnly = true)
    override fun findNicknameByUserSeq(userSeq: Long): String? {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return user?.nickname
    }
}
