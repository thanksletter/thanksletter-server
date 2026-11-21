package com.thanksletter.modules.lock.exception

import com.thanksletter.modules.api.exception.BusinessException
import com.thanksletter.modules.lock.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS

sealed class LockTypeException(
    codeAndMessage: LockCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun of(
            codeAndMessage: LockCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): LockTypeException {
            val exception = when (codeAndMessage) {
                REQUEST_IN_PROGRESS -> RequestInProgressException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
            return exception
        }
    }
}
