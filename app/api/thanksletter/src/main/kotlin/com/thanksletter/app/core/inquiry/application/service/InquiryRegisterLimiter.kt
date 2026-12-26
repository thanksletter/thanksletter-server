package com.thanksletter.app.core.inquiry.application.service

import com.thanksletter.app.common.quota.RequestQuotaChecker
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_REGISTER_LIMIT_EXCEEDED
import com.thanksletter.app.core.inquiry.exception.InquiryTypeException
import com.thanksletter.domain.inquiry.InquiryRegisterPolicy.REGISTER_LIMIT
import com.thanksletter.domain.inquiry.InquiryRegisterPolicy.REGISTER_LIMIT_PERIOD
import org.springframework.stereotype.Component

@Component
class InquiryRegisterLimiter(
    private val requestQuotaChecker: RequestQuotaChecker
) {

    companion object {
        private const val QUOTA_NAME = "inquiry-register"
    }

    fun checkAndConsume(userSeq: Long) {
        val allowed = requestQuotaChecker.consumeOrAllowOnFailure(
            name = QUOTA_NAME,
            userSeq = userSeq,
            limit = REGISTER_LIMIT,
            period = REGISTER_LIMIT_PERIOD
        )
        if (!allowed) {
            throw InquiryTypeException.from(codeAndMessage = INQUIRY_REGISTER_LIMIT_EXCEEDED)
        }
    }
}
