package com.thanksletter.storage.rdb.core.shorturl.repository

import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlJpaEntity
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType

interface ShortUrlQueryRepository {
    fun findActiveByCode(code: String): ShortUrlJpaEntity?

    fun findByTargetTypeAndTargetToken(
        targetType: ShortUrlTargetType,
        targetToken: String
    ): ShortUrlJpaEntity?
}
