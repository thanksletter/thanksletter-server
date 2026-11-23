package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_DELETE_FORBIDDEN
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_FORBIDDEN
import com.thanksletter.modules.api.exception.BusinessException

sealed class RollingPaperTypeException(
    codeAndMessage: RollingPaperCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: RollingPaperCodeAndMessage): RollingPaperTypeException {
            val exception = of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
            return exception
        }

        fun of(
            codeAndMessage: RollingPaperCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): RollingPaperTypeException {
            val exception = when (codeAndMessage) {
                POST_IT_DELETE_FORBIDDEN -> PostItDeleteForbiddenException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                POST_IT_RESTORE_FORBIDDEN -> PostItRestoreForbiddenException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                POST_IT_NOT_FOUND -> PostItNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                POST_IT_RESTORE_EXPIRED -> PostItRestoreExpiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                PERSONAL_ROLLING_PAPER_ALREADY_EXISTS -> PersonalRollingPaperAlreadyExistsException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
            return exception
        }
    }
}
