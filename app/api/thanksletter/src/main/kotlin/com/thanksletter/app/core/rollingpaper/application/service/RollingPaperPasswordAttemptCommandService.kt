package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPasswordAttemptCommandUseCase
import com.thanksletter.storage.memory.core.rollingpaper.RollingPaperPasswordAttemptCommandRepository
import java.time.Duration
import org.springframework.stereotype.Service

@Service
class RollingPaperPasswordAttemptCommandService(
    private val rollingPaperPasswordAttemptCommandRepository: RollingPaperPasswordAttemptCommandRepository
) : RollingPaperPasswordAttemptCommandUseCase {

    companion object {
        val PASSWORD_ATTEMPT_BLOCK_DURATION: Duration = Duration.ofMinutes(10)
    }

    override fun increasePasswordAttemptCount(
        rollingPaperSeq: Long,
        clientIp: String
    ): Long {
        val attemptCount = rollingPaperPasswordAttemptCommandRepository.increaseAttemptCount(
            rollingPaperSeq = rollingPaperSeq,
            clientIp = clientIp,
            expiration = PASSWORD_ATTEMPT_BLOCK_DURATION
        )
        return attemptCount
    }
}
