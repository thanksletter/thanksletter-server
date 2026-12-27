package com.thanksletter.modules.api.log

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST
import org.springframework.web.context.request.RequestContextHolder

object RequestLogAttributes {
    const val USER_SEQ_ATTRIBUTE = "com.thanksletter.log.userSeq"
    const val CODE_AND_MESSAGE_ATTRIBUTE = "com.thanksletter.log.codeAndMessage"
    const val EXCEPTION_ATTRIBUTE = "com.thanksletter.log.exception"

    fun recordUserSeq(userSeq: Long) {
        recordAttribute(
            name = USER_SEQ_ATTRIBUTE,
            value = userSeq
        )
    }

    fun recordError(
        codeAndMessage: CodeAndMessage,
        exception: Exception
    ) {
        recordAttribute(
            name = CODE_AND_MESSAGE_ATTRIBUTE,
            value = codeAndMessage
        )
        recordAttribute(
            name = EXCEPTION_ATTRIBUTE,
            value = exception
        )
    }

    private fun recordAttribute(
        name: String,
        value: Any
    ) {
        RequestContextHolder.getRequestAttributes()?.setAttribute(
            name,
            value,
            SCOPE_REQUEST
        )
    }
}
