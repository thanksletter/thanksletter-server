package com.thanksletter.domain.inquiry

import java.time.Duration

object InquiryRegisterPolicy {

    const val REGISTER_LIMIT = 3
    val REGISTER_LIMIT_PERIOD: Duration = Duration.ofMinutes(1)
}
