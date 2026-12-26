package com.thanksletter.storage.memory.core.quota

import java.time.Duration
import java.util.UUID
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.DefaultRedisScript
import org.springframework.stereotype.Repository

@Repository
internal class RequestQuotaRedisDao(
    private val stringRedisTemplate: StringRedisTemplate
) : RequestQuotaRepository {

    companion object {
        private val CONSUME_SCRIPT = DefaultRedisScript(
            """
            local time = redis.call('time')
            local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)
            local period = tonumber(ARGV[2])
            redis.call('zremrangebyscore', KEYS[1], '-inf', now - period)
            if redis.call('zcard', KEYS[1]) >= tonumber(ARGV[1]) then
              return 0
            end
            redis.call('zadd', KEYS[1], now, ARGV[3])
            redis.call('pexpire', KEYS[1], period)
            return 1
            """.trimIndent(),
            Long::class.java
        )
    }

    override fun tryConsume(
        name: String,
        userSeq: Long,
        limit: Int,
        period: Duration
    ): Boolean {
        val requestQuotaKeys = listOf("request-quota:$name:$userSeq")
        return stringRedisTemplate.execute(
            CONSUME_SCRIPT,
            requestQuotaKeys,
            limit.toString(),
            period.toMillis().toString(),
            UUID.randomUUID().toString()
        ) == 1L
    }
}
