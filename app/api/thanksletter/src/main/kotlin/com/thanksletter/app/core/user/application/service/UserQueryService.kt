package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.storage.rdb.core.user.repository.UserBlockQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserQueryService(
    private val userQueryRepository: UserQueryRepository,
    private val userBlockQueryRepository: UserBlockQueryRepository,
    private val userSocialAccountQueryRepository: UserSocialAccountQueryRepository
) : UserQueryUseCase {

    @Transactional(readOnly = true)
    override fun existsActiveUserByUserSeq(userSeq: Long): Boolean {
        return userQueryRepository.existsActiveByUserSeq(userSeq = userSeq)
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
        val userSocialAccount = userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return userSocialAccount?.nickname
    }
}
