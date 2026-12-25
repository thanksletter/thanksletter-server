package com.thanksletter.app.core.shorturl.application.dto.command

import com.thanksletter.domain.shorturl.ShortUrlTargetType

data class ShortUrlCreateCommand(
    val targetType: ShortUrlTargetType,
    val targetToken: String
)
