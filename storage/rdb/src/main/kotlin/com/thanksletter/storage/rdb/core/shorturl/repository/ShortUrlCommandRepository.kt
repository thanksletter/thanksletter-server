package com.thanksletter.storage.rdb.core.shorturl.repository

import com.thanksletter.domain.shorturl.ShortUrlTargetType

interface ShortUrlCommandRepository {
    fun insertIgnoringDuplicate(
        code: String,
        targetType: ShortUrlTargetType,
        targetToken: String
    )
}
