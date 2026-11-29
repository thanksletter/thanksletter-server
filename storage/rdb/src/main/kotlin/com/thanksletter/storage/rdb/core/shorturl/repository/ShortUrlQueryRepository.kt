package com.thanksletter.storage.rdb.core.shorturl.repository

import com.thanksletter.domain.shorturl.ShortUrlTargetType
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlJpaEntity

interface ShortUrlQueryRepository {
    fun findActiveByCode(code: String): ShortUrlJpaEntity?

    fun findByTargetTypeAndTargetToken(
        targetType: ShortUrlTargetType,
        targetToken: String
    ): ShortUrlJpaEntity?
}
