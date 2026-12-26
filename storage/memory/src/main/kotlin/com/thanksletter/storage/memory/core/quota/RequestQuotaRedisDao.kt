package com.thanksletter.storage.memory.core.quota

import java.time.Duration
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
            local used = tonumber(redis.call('get', KEYS[1]) or '0')
            if used + tonumber(ARGV[1]) > tonumber(ARGV[2]) then
              return 0
            end
            redis.call('incrby', KEYS[1], ARGV[1])
            if used == 0 then
              redis.call('pexpire', KEYS[1], ARGV[3])
            end
            return 1
            """.trimIndent(),
            Long::class.java
        )
    }

    override fun tryConsume(
        name: String,
        userSeq: Long,
        count: Int,
        limit: Int,
        period: Duration
    ): Boolean {
        return stringRedisTemplate.execute(
            CONSUME_SCRIPT,
            listOf("$name:quota:$userSeq"),
            count.toString(),
            limit.toString(),
            period.toMillis().toString()
        ) == 1L
    }
}
