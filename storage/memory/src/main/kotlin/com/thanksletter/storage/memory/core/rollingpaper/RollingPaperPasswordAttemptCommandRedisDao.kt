package com.thanksletter.storage.memory.core.rollingpaper

import com.thanksletter.storage.memory.core.rollingpaper.RollingPaperPasswordAttemptKeys.createPasswordAttemptKey
import java.time.Duration
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.DefaultRedisScript
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPasswordAttemptCommandRedisDao(
    private val stringRedisTemplate: StringRedisTemplate
) : RollingPaperPasswordAttemptCommandRepository {

    companion object {
        private val INCREASE_SCRIPT = DefaultRedisScript(
            """
            local count = redis.call('incr', KEYS[1])
            if count == 1 then
              redis.call('expire', KEYS[1], ARGV[1])
            end
            return count
            """.trimIndent(),
            Long::class.java
        )
    }

    override fun increaseAttemptCount(
        rollingPaperSeq: Long,
        clientIp: String,
        expiration: Duration
    ): Long {
        val passwordAttemptKeys = listOf(
            createPasswordAttemptKey(
                rollingPaperSeq = rollingPaperSeq,
                clientIp = clientIp
            )
        )
        val attemptCount = stringRedisTemplate.execute(
            INCREASE_SCRIPT,
            passwordAttemptKeys,
            expiration.seconds.toString()
        )
        return attemptCount
    }
}
