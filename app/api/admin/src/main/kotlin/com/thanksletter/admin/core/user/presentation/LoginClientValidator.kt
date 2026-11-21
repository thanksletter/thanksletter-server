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
                detailMessage = "로그인 콜백 요청에 인가 코드나 상태 값이 비어 있습니다."
            )
        }
    }
}
