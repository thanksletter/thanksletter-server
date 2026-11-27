package com.thanksletter.modules.api.response

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

class Payload<T>(
    val code: Int,
    val message: String,
    val data: T?
) {

    companion object {
        fun <T> of(
            codeAndMessage: CodeAndMessage,
            data: T?
        ): Payload<T> {
            return Payload(
                code = codeAndMessage.code,
                message = codeAndMessage.message,
                data = data
            )
        }
    }
}
