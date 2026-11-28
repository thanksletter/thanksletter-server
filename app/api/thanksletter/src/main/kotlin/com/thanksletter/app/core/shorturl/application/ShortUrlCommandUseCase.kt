package com.thanksletter.app.core.shorturl.application

import com.thanksletter.app.core.shorturl.application.command.ShortUrlCreateCommand

interface ShortUrlCommandUseCase {
    fun createShortUrl(command: ShortUrlCreateCommand): String
}
