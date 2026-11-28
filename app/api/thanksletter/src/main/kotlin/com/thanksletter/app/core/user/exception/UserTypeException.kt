package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_BLOCKED_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_BLOCK_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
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
                USER_NOT_FOUND -> UserNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                USER_BLOCK_NOT_FOUND -> UserBlockNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ALREADY_BLOCKED_USER -> AlreadyBlockedUserException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
            return exception
        }
    }
}
