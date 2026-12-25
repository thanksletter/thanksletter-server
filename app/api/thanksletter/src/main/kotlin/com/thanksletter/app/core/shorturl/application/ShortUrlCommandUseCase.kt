package com.thanksletter.app.core.shorturl.application

import com.thanksletter.app.core.shorturl.application.dto.command.ShortUrlCreateCommand

interface ShortUrlCommandUseCase {
    fun createShortUrl(command: ShortUrlCreateCommand): String
}
