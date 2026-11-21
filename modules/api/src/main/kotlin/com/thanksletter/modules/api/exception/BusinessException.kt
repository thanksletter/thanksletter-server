package com.thanksletter.modules.api.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

open class BusinessException(
    val codeAndMessage: CodeAndMessage,
    val detailMessage: String?,
    cause: Throwable?
) : RuntimeException(
    codeAndMessage.name,
    cause
)
