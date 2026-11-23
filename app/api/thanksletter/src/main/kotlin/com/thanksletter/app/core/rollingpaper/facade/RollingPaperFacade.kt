package com.thanksletter.app.core.rollingpaper.facade

import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class RollingPaperFacade(
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperCommandService: RollingPaperCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX = "rolling-paper-create"
    }

    fun createRollingPaper(command: RollingPaperCreateCommand): String {
        val rollingPaperId = lockExecutor.executeWithLockWithoutWait(key = createRollingPaperCreateLockKey(userSeq = command.userSeq)) {
            createRollingPaperWithoutDuplicatePersonal(command = command)
        }
        return rollingPaperId
    }

    private fun createRollingPaperWithoutDuplicatePersonal(command: RollingPaperCreateCommand): String {
        if (command.isPersonal() && rollingPaperQueryService.existsPersonalRollingPaperByUserSeq(userSeq = command.userSeq)) {
            throw RollingPaperTypeException.from(codeAndMessage = PERSONAL_ROLLING_PAPER_ALREADY_EXISTS)
        }
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = command)
        return rollingPaperId
    }

    private fun createRollingPaperCreateLockKey(userSeq: Long): String {
        return "$ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX:$userSeq"
    }
}
