package com.thanksletter.app.core.rollingpaper.application

interface RollingPaperPasswordAttemptCommandUseCase {
    fun increasePasswordAttemptCount(
        rollingPaperSeq: Long,
        clientIp: String
    ): Long
}
