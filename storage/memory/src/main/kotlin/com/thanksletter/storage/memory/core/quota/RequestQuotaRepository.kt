package com.thanksletter.storage.memory.core.quota

import java.time.Duration

interface RequestQuotaRepository {
    fun tryConsume(
        name: String,
        userSeq: Long,
        limit: Int,
        period: Duration
    ): Boolean
}
