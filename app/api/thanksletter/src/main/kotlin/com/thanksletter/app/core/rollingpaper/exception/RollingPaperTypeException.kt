package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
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
                POST_IT_NOT_FOUND -> PostItNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_NOT_FOUND -> RollingPaperNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                POST_IT_RESTORE_EXPIRED -> PostItRestoreExpiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                PERSONAL_ROLLING_PAPER_UNDELETABLE -> PersonalRollingPaperUndeletableException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_RESTORE_EXPIRED -> RollingPaperRestoreExpiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED -> RollingPaperPasswordAttemptExceededException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
            return exception
        }
    }
}
