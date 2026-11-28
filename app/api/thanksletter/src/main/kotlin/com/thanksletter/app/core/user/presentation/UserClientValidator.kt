package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.presentation.request.UserBlockCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import org.springframework.stereotype.Component

@Component
class UserClientValidator {

    fun validateUserBlockCreateRequest(request: UserBlockCreateRequest) {
        val blockedUserSeq = request.blockedUserSeq
        if (blockedUserSeq == null || blockedUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "차단할 사용자가 올바르지 않습니다."
            )
        }
    }

    fun validateBlockedUserSeq(blockedUserSeq: Long) {
        if (blockedUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "차단을 해제할 사용자가 올바르지 않습니다."
            )
        }
    }
}
