package com.thanksletter.app.core.shorturl.application.command

import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType

data class ShortUrlCreateCommand(
    val targetType: ShortUrlTargetType,
    val targetToken: String
)
