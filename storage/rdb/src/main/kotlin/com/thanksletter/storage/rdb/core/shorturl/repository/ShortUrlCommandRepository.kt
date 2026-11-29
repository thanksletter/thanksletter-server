package com.thanksletter.storage.rdb.core.shorturl.repository

import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType

interface ShortUrlCommandRepository {
    fun insertIgnoringDuplicate(
        code: String,
        targetType: ShortUrlTargetType,
        targetToken: String
    )
}
