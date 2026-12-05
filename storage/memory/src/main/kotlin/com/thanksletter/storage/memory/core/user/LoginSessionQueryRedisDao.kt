package com.thanksletter.storage.memory.core.user

import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createLoginSessionKey
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Repository

@Repository
internal class LoginSessionQueryRedisDao(
    private val stringRedisTemplate: StringRedisTemplate
) : LoginSessionQueryRepository {

    override fun existsByUserSeqAndSessionId(
        userSeq: Long,
        sessionId: String
    ): Boolean {
        val loginSessionKey = createLoginSessionKey(
            userSeq = userSeq,
            sessionId = sessionId
        )
        return stringRedisTemplate.hasKey(loginSessionKey) == true
    }
}
