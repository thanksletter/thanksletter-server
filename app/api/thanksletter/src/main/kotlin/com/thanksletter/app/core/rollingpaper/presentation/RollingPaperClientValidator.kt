package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.INVALID_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import org.springframework.stereotype.Component

@Component
class RollingPaperClientValidator {

    companion object {
        private val ID_PATTERN = Regex(pattern = "^[A-Za-z0-9]{10}$")
    }

    fun validatePostItId(postItId: String) {
        if (!ID_PATTERN.matches(input = postItId)) {
            throw CommonException.of(
                codeAndMessage = INVALID_REQUEST,
                detailMessage = "포스트잇 Id가 올바르지 않습니다."
            )
        }
    }
}
