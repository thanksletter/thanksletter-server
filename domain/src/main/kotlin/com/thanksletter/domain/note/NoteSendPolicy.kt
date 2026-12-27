package com.thanksletter.domain.note

import java.time.Duration

object NoteSendPolicy {

    const val SEND_LIMIT = 10
    val SEND_LIMIT_PERIOD: Duration = Duration.ofMinutes(1)
}
