package com.thanksletter.storage.memory.core.image

import java.time.Duration

interface ImageUploadQuotaRepository {
    fun tryConsume(
        userSeq: Long,
        count: Int,
        limit: Int,
        period: Duration
    ): Boolean
}
