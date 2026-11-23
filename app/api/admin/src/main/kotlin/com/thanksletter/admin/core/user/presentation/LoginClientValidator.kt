package com.thanksletter.admin.core.user.presentation

import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.INVALID_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import org.springframework.stereotype.Component

@Component
class LoginClientValidator {

    fun validateCallbackParameters(
        code: String,
        state: String
    ) {
        if (code.isBlank() || state.isBlank()) {
            throw CommonException.of(
                codeAndMessage = INVALID_REQUEST,
                detailMessage = "카카오 로그인 요청 값이 비어 있습니다."
            )
        }
    }
}
