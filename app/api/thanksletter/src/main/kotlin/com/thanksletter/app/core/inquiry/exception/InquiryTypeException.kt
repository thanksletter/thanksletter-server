package com.thanksletter.app.core.inquiry.exception

import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_NOT_FOUND
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_REGISTER_LIMIT_EXCEEDED
import com.thanksletter.modules.api.exception.BusinessException

sealed class InquiryTypeException(
    codeAndMessage: InquiryCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: InquiryCodeAndMessage): InquiryTypeException {
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: InquiryCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): InquiryTypeException {
            return when (codeAndMessage) {
                INQUIRY_NOT_FOUND -> InquiryNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                INQUIRY_REGISTER_LIMIT_EXCEEDED -> InquiryRegisterLimitExceededException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
