package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserQueryService(
    private val userSocialAccountQueryRepository: UserSocialAccountQueryRepository
) : UserQueryUseCase {

    @Transactional(readOnly = true)
    override fun findNicknameByUserSeq(userSeq: Long): String? {
        val userSocialAccount = userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = userSeq)
        return userSocialAccount?.nickname
    }
}
