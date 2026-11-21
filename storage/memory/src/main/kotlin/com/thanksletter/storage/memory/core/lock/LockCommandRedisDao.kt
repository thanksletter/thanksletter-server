package com.thanksletter.storage.memory.core.lock

import java.time.Duration
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.DefaultRedisScript
import org.springframework.stereotype.Repository

@Repository
internal class LockCommandRedisDao(
    private val stringRedisTemplate: StringRedisTemplate
) : LockCommandRepository {

    companion object {
        private const val LOCK_KEY_PREFIX = "lock"
        private val RELEASE_SCRIPT = DefaultRedisScript(
            """
            if redis.call('get', KEYS[1]) == ARGV[1] then
              return redis.call('del', KEYS[1])
            end
            return 0
            """.trimIndent(),
            Long::class.java
        )
    }

    override fun acquire(
        key: String,
        lockToken: String,
        expiration: Duration
    ): Boolean {
        val acquired = stringRedisTemplate.opsForValue().setIfAbsent(
            createLockKey(key = key),
            lockToken,
            expiration
        )
        return acquired == true
    }

    override fun releaseByKeyAndLockToken(
        key: String,
        lockToken: String
    ) {
        val lockKeys = listOf(createLockKey(key = key))
        stringRedisTemplate.execute(
            RELEASE_SCRIPT,
            lockKeys,
            lockToken
        )
    }

    private fun createLockKey(key: String): String {
        return "$LOCK_KEY_PREFIX:$key"
    }
}
