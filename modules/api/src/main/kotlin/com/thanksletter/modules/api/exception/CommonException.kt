package com.thanksletter.modules.api.exception

import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage

class CommonException private constructor(
    codeAndMessage: CommonCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun of(
            codeAndMessage: CommonCodeAndMessage,
            detailMessage: String,
            cause: Throwable? = null
        ): CommonException {
            return CommonException(
                codeAndMessage = codeAndMessage,
                detailMessage = detailMessage,
                cause = cause
            )
        }
    }
}
