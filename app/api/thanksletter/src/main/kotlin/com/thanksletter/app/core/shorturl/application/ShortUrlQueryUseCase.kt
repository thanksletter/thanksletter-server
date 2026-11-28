package com.thanksletter.app.core.shorturl.application

interface ShortUrlQueryUseCase {
    fun findRedirectUrlByCode(code: String): String
}
