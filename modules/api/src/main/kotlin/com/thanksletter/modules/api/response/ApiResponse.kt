package com.thanksletter.modules.api.response

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class ApiResponse<T> private constructor(
    codeAndMessage: CodeAndMessage,
    data: T?
) : ResponseEntity<Payload<T>>(
    Payload.of(
        codeAndMessage = codeAndMessage,
        data = data
    ),
    HttpStatus.valueOf(codeAndMessage.code)
) {

    companion object {
        fun <T> of(
            codeAndMessage: CodeAndMessage,
            data: T
        ): ApiResponse<T> {
            return ApiResponse(
                codeAndMessage = codeAndMessage,
                data = data
            )
        }
    }
}
