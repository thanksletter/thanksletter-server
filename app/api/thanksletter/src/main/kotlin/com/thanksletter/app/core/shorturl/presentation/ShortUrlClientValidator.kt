package com.thanksletter.app.core.shorturl.presentation

import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_NOT_FOUND
import com.thanksletter.app.core.shorturl.exception.ShortUrlTypeException
import org.springframework.stereotype.Component

@Component
class ShortUrlClientValidator {

    companion object {
        private val CODE_PATTERN = Regex(pattern = "^[A-Za-z0-9]{8}$")
    }

    fun validateCode(code: String) {
        if (!CODE_PATTERN.matches(input = code)) {
            throw ShortUrlTypeException.from(codeAndMessage = SHORT_URL_NOT_FOUND)
        }
    }
}
