package com.thanksletter.storage.memory.core.quota

import java.time.Duration

interface RequestQuotaRepository {
    fun tryConsume(
        name: String,
        userSeq: Long,
        count: Int,
        limit: Int,
        period: Duration
    ): Boolean
}
