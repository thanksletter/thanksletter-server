package com.thanksletter.app.core.inquiry.exception

import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_REGISTER_LIMIT_EXCEEDED

internal class InquiryRegisterLimitExceededException(
    detailMessage: String?,
    cause: Throwable?
) : InquiryTypeException(
    codeAndMessage = INQUIRY_REGISTER_LIMIT_EXCEEDED,
    detailMessage = detailMessage,
    cause = cause
)
