package com.thanksletter.app.core.shorturl.application.command

import com.thanksletter.domain.shorturl.ShortUrlTargetType

data class ShortUrlCreateCommand(
    val targetType: ShortUrlTargetType,
    val targetToken: String
)
