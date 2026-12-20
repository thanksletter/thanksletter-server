package com.thanksletter.storage.memory.core.user

import com.thanksletter.storage.memory.core.user.LoginSessionKeys.AGREED_TERMS_VERSIONS
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.PREVIOUS_REFRESH_TOKEN
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.PREVIOUS_REFRESH_TOKEN_EXPIRES_AT
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.REFRESH_TOKEN
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createLoginSessionKey
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createUserLoginSessionsKey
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
            redis.call('sadd', KEYS[2], ARGV[3])
            if redis.call('ttl', KEYS[2]) < tonumber(ARGV[2]) then
              redis.call('expire', KEYS[2], ARGV[2])
            end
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
              redis.call('sadd', KEYS[2], ARGV[5])
              if redis.call('ttl', KEYS[2]) < tonumber(ARGV[3]) then
                redis.call('expire', KEYS[2], ARGV[3])
              end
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
        private val UPDATE_AGREED_TERMS_VERSIONS_SCRIPT = DefaultRedisScript(
            """
            if redis.call('hexists', KEYS[1], '$REFRESH_TOKEN') == 0 then
              return 0
            end
            redis.call('hset', KEYS[1], '$AGREED_TERMS_VERSIONS', ARGV[1])
            return 1
            """.trimIndent(),
            Long::class.java
        )
        private val DELETE_SCRIPT = DefaultRedisScript(
            """
            redis.call('del', KEYS[1])
            redis.call('srem', KEYS[2], ARGV[1])
            return 1
            """.trimIndent(),
            Long::class.java
        )
        private val DELETE_ALL_SCRIPT = DefaultRedisScript(
            """
            local sessionIds = redis.call('smembers', KEYS[1])
            for _, sessionId in ipairs(sessionIds) do
              redis.call('del', ARGV[1] .. sessionId)
            end
            redis.call('del', KEYS[1])
            return #sessionIds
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
            ),
            createUserLoginSessionsKey(userSeq = userSeq)
        )
        stringRedisTemplate.execute(
            SAVE_SCRIPT,
            loginSessionKeys,
            refreshToken,
            expiration.seconds.toString(),
            sessionId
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
            ),
            createUserLoginSessionsKey(userSeq = userSeq)
        )
        return stringRedisTemplate.execute(
            REPLACE_REFRESH_TOKEN_SCRIPT,
            loginSessionKeys,
            currentRefreshToken,
            newRefreshToken,
            expiration.seconds.toString(),
            reuseGracePeriod.seconds.toString(),
            sessionId
        )
    }

    override fun deleteByUserSeqAndSessionId(
        userSeq: Long,
        sessionId: String
    ) {
        val loginSessionKeys = listOf(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            ),
            createUserLoginSessionsKey(userSeq = userSeq)
        )
        stringRedisTemplate.execute(
            DELETE_SCRIPT,
            loginSessionKeys,
            sessionId
        )
    }

    override fun deleteAllByUserSeq(userSeq: Long) {
        val userLoginSessionsKeys = listOf(createUserLoginSessionsKey(userSeq = userSeq))
        val loginSessionKeyPrefix = createLoginSessionKey(
            userSeq = userSeq,
            sessionId = ""
        )
        stringRedisTemplate.execute(
            DELETE_ALL_SCRIPT,
            userLoginSessionsKeys,
            loginSessionKeyPrefix
        )
    }

    override fun updateAgreedTermsVersions(
        userSeq: Long,
        sessionId: String,
        agreedTermsVersions: String
    ) {
        val loginSessionKeys = listOf(
            createLoginSessionKey(
                userSeq = userSeq,
                sessionId = sessionId
            )
        )
        stringRedisTemplate.execute(
            UPDATE_AGREED_TERMS_VERSIONS_SCRIPT,
            loginSessionKeys,
            agreedTermsVersions
        )
    }
}
