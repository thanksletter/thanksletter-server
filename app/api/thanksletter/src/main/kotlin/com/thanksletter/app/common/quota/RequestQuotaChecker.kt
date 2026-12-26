package com.thanksletter.app.common.quota

import com.thanksletter.app.log
import com.thanksletter.storage.memory.core.quota.RequestQuotaRepository
import com.thanksletter.support.log.ExceptionSummary.summarize
import java.time.Duration
import org.springframework.dao.DataAccessException
import org.springframework.stereotype.Component

@Component
class RequestQuotaChecker(
    private val requestQuotaRepository: RequestQuotaRepository
) {

    fun consumeOrAllowOnFailure(
        name: String,
        userSeq: Long,
        limit: Int,
        period: Duration
    ): Boolean {
        try {
            return requestQuotaRepository.tryConsume(
                name = name,
                userSeq = userSeq,
                limit = limit,
                period = period
            )
        } catch (ex: DataAccessException) {
            log.warn(
                "요청 횟수를 확인하지 못했습니다. 대상: {}, 원인: {}",
                name,
                summarize(exception = ex)
            )
            return true
        }
    }
}
