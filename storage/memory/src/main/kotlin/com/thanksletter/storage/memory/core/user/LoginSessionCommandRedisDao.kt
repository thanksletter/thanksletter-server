package com.thanksletter.storage.memory.core.user

import com.thanksletter.storage.memory.core.user.LoginSessionKeys.REFRESH_TOKEN
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createLoginSessionKey
import java.time.Duration
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.DefaultRedisScript
import org.springframework.stereotype.Repository

@Repository
internal class LoginSessionCommandRedisDao(
    private val stringRedisTemplate: StringRedisTemplate
) : LoginSessionCommandRepository {

    companion object {
        private val SAVE_SCRIPT = DefaultRedisScript(
            """
            redis.call('del', KEYS[1])
            redis.call('hset', KEYS[1], '$REFRESH_TOKEN', ARGV[1])
            redis.call('expire', KEYS[1], ARGV[2])
            return 1
            """.trimIndent(),
            Long::class.java
        )
    }

    override fun save(
        userSeq: Long,
        sessionId: String,
        refreshToken: String,
        expiration: Duration
    ) {
        val loginSessionKeys = listOf(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            )
        )
        stringRedisTemplate.execute(
            SAVE_SCRIPT,
            loginSessionKeys,
            refreshToken,
            expiration.seconds.toString()
        )
    }

    override fun deleteByUserSeqAndSessionId(
        userSeq: Long,
        sessionId: String
    ) {
        val loginSessionKey = createLoginSessionKey(
            userSeq = userSeq,
            sessionId = sessionId
        )
        stringRedisTemplate.delete(loginSessionKey)
    }
}
