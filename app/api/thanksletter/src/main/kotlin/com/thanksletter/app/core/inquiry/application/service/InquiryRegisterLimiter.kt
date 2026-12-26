package com.thanksletter.app.core.inquiry.application.service

import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_REGISTER_LIMIT_EXCEEDED
import com.thanksletter.app.core.inquiry.exception.InquiryTypeException
import com.thanksletter.domain.inquiry.InquiryRegisterPolicy.REGISTER_LIMIT
import com.thanksletter.domain.inquiry.InquiryRegisterPolicy.REGISTER_LIMIT_PERIOD
import com.thanksletter.storage.memory.core.quota.RequestQuotaRepository
import org.springframework.stereotype.Component

@Component
class InquiryRegisterLimiter(
    private val requestQuotaRepository: RequestQuotaRepository
) {

    companion object {
        private const val QUOTA_NAME = "inquiry-register"
    }

    fun checkAndConsume(userSeq: Long) {
        val allowed = requestQuotaRepository.tryConsume(
            name = QUOTA_NAME,
            userSeq = userSeq,
            count = 1,
            limit = REGISTER_LIMIT,
            period = REGISTER_LIMIT_PERIOD
        )
        if (!allowed) {
            throw InquiryTypeException.from(codeAndMessage = INQUIRY_REGISTER_LIMIT_EXCEEDED)
        }
    }
}
