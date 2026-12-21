package com.thanksletter.app.core.user.exception

import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_AGREED_TERMS_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_BLOCKED_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_NICKNAME_REQUIRED
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.UNDER_14_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_BLOCK_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_UID_GENERATION_FAILED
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
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: UserCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): UserTypeException {
            return when (codeAndMessage) {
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
                LOGIN_REQUIRED -> LoginRequiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                UNDER_14_USER -> Under14UserException(
                    detailMessage = detailMessage,
                    cause = cause
                )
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
                ALREADY_AGREED_TERMS_USER -> AlreadyAgreedTermsUserException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                USER_UID_GENERATION_FAILED -> UserUidGenerationFailedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                SOCIAL_LOGIN_UNAVAILABLE -> SocialLoginUnavailableException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
