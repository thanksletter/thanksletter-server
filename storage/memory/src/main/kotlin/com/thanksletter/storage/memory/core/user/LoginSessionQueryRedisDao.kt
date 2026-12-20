package com.thanksletter.storage.memory.core.user

import com.thanksletter.storage.memory.core.user.LoginSessionKeys.AGREED_TERMS_VERSIONS
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.REFRESH_TOKEN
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

    override fun findByUserSeqAndSessionId(
        userSeq: Long,
        sessionId: String
    ): LoginSessionRedisEntity? {
        val loginSessionKey = createLoginSessionKey(
            userSeq = userSeq,
            sessionId = sessionId
        )
        val fieldNames = listOf(
            REFRESH_TOKEN,
            AGREED_TERMS_VERSIONS
        )
        val values = stringRedisTemplate.opsForHash<String, String>().multiGet(loginSessionKey, fieldNames)
        if (values[0] == null) {
            return null
        }
        return LoginSessionRedisEntity(agreedTermsVersions = values[1])
    }
}
