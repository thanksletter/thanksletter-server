package com.thanksletter.app.core.inquiry.exception

import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_NOT_FOUND

internal class InquiryNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : InquiryTypeException(
    codeAndMessage = INQUIRY_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
