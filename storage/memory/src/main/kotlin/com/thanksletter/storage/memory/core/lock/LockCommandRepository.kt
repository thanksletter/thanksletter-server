package com.thanksletter.storage.memory.core.lock

import java.time.Duration

interface LockCommandRepository {
    fun acquire(
        key: String,
        lockToken: String,
        expiration: Duration
    ): Boolean

    fun releaseByKeyAndLockToken(
        key: String,
        lockToken: String
    )
}
