package com.thanksletter.admin.core.user.exception

import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.WITHDRAWN_USER
import com.thanksletter.modules.api.exception.BusinessException

sealed class UserTypeException(
    codeAndMessage: UserCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: UserCodeAndMessage): UserTypeException {
            val exception = of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
            return exception
        }

        fun of(
            codeAndMessage: UserCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): UserTypeException {
            val exception = when (codeAndMessage) {
                INVALID_LOGIN_STATE -> InvalidLoginStateException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                INVALID_SOCIAL_LOGIN_CODE -> InvalidSocialLoginCodeException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                SOCIAL_NICKNAME_REQUIRED -> SocialNicknameRequiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                WITHDRAWN_USER -> WithdrawnUserException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                SOCIAL_LOGIN_UNAVAILABLE -> SocialLoginUnavailableException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
            return exception
        }
    }
}
