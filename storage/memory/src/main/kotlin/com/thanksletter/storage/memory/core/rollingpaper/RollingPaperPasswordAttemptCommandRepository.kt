package com.thanksletter.storage.memory.core.rollingpaper

import java.time.Duration

interface RollingPaperPasswordAttemptCommandRepository {
    fun increaseAttemptCount(
        rollingPaperSeq: Long,
        clientIp: String,
        expiration: Duration
    ): Long
}
