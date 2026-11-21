package com.thanksletter.storage.memory.core.user

import java.time.Duration

interface LoginStateCommandRepository {
    fun save(
        state: String,
        expiration: Duration
    )

    fun deleteByState(state: String): Boolean
}
