package com.thanksletter.modules.auth.exception

class TokenTypeException(
    message: String,
    cause: Throwable
) : RuntimeException(
    message,
    cause
)
