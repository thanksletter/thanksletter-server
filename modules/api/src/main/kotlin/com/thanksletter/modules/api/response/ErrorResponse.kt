package com.thanksletter.modules.api.response

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

class ErrorResponse(
    val code: Int,
    val message: String
) {

    companion object {
        fun from(codeAndMessage: CodeAndMessage): ErrorResponse {
            return ErrorResponse(
                code = codeAndMessage.code,
                message = codeAndMessage.message
            )
        }
    }
}
