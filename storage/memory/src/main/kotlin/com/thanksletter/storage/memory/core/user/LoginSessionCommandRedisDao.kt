package com.thanksletter.storage.memory.core.user

import com.thanksletter.storage.memory.core.user.LoginSessionKeys.PREVIOUS_REFRESH_TOKEN
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.PREVIOUS_REFRESH_TOKEN_EXPIRES_AT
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
        private val REPLACE_REFRESH_TOKEN_SCRIPT = DefaultRedisScript(
            """
            local now = tonumber(redis.call('time')[1])
            local currentRefreshToken = redis.call('hget', KEYS[1], '$REFRESH_TOKEN')
            if currentRefreshToken == ARGV[1] then
              redis.call(
                'hset', KEYS[1],
                '$REFRESH_TOKEN', ARGV[2],
                '$PREVIOUS_REFRESH_TOKEN', ARGV[1],
                '$PREVIOUS_REFRESH_TOKEN_EXPIRES_AT', now + tonumber(ARGV[4])
              )
              redis.call('expire', KEYS[1], ARGV[3])
              return ARGV[2]
            end
            local previousRefreshToken = redis.call('hget', KEYS[1], '$PREVIOUS_REFRESH_TOKEN')
            local previousExpiresAt = tonumber(redis.call('hget', KEYS[1], '$PREVIOUS_REFRESH_TOKEN_EXPIRES_AT'))
            if currentRefreshToken and previousRefreshToken == ARGV[1] and previousExpiresAt and now <= previousExpiresAt then
              return currentRefreshToken
            end
            return false
            """.trimIndent(),
            String::class.java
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

    override fun replaceRefreshToken(
        userSeq: Long,
        sessionId: String,
        currentRefreshToken: String,
        newRefreshToken: String,
        expiration: Duration,
        reuseGracePeriod: Duration
    ): String? {
        val loginSessionKeys = listOf(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            )
        )
        return stringRedisTemplate.execute(
            REPLACE_REFRESH_TOKEN_SCRIPT,
            loginSessionKeys,
            currentRefreshToken,
            newRefreshToken,
            expiration.seconds.toString(),
            reuseGracePeriod.seconds.toString()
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
