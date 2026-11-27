package com.thanksletter.modules.api.response

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

class ApiResponse<T> private constructor(
    codeAndMessage: CodeAndMessage,
    data: T?
) : ResponseEntity<Payload<T>>(
    createPayload(
        codeAndMessage = codeAndMessage,
        data = data
    ),
    HttpStatus.valueOf(codeAndMessage.code)
) {

    companion object {
        fun <T> from(codeAndMessage: CodeAndMessage): ApiResponse<T> {
            return ApiResponse(
                codeAndMessage = codeAndMessage,
                data = null
            )
        }

        fun <T> of(
            codeAndMessage: CodeAndMessage,
            data: T
        ): ApiResponse<T> {
            return ApiResponse(
                codeAndMessage = codeAndMessage,
                data = data
            )
        }

        private fun <T> createPayload(
            codeAndMessage: CodeAndMessage,
            data: T?
        ): Payload<T>? {
            if (codeAndMessage.code == HttpStatus.NO_CONTENT.value()) {
                return null
            }
            val payload = Payload.of(
                codeAndMessage = codeAndMessage,
                data = data
            )
            return payload
        }
    }
}
