package com.thanksletter.storage.memory.core.user

import java.time.Duration
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Repository

@Repository
internal class LoginStateCommandRedisDao(
    private val stringRedisTemplate: StringRedisTemplate
) : LoginStateCommandRepository {

    companion object {
        private const val LOGIN_STATE_KEY_PREFIX = "login-state"
        private const val SAVED = "1"
    }

    override fun save(
        state: String,
        expiration: Duration
    ) {
        stringRedisTemplate.opsForValue().set(
            createLoginStateKey(state = state),
            SAVED,
            expiration
        )
    }

    override fun deleteByState(state: String): Boolean {
        val deleted = stringRedisTemplate.delete(createLoginStateKey(state = state))
        return deleted == true
    }

    private fun createLoginStateKey(state: String): String {
        return "$LOGIN_STATE_KEY_PREFIX:$state"
    }
}
