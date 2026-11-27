package com.thanksletter.app.core.rollingpaper.facade

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class RollingPaperPostItFacade(
    private val rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val POST_IT_CREATE_LOCK_KEY_PREFIX = "rolling-paper-post-it-create"
    }

    fun createRollingPaperPostIt(command: RollingPaperPostItCreateCommand): String {
        val lockKey = createPostItCreateLockKey(
            userSeq = command.userSeq,
            rollingPaperId = command.rollingPaperId
        )
        val postItId = lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            rollingPaperPostItCommandService.createRollingPaperPostIt(command = command)
        }
        return postItId
    }

    private fun createPostItCreateLockKey(
        userSeq: Long,
        rollingPaperId: String
    ): String {
        return "$POST_IT_CREATE_LOCK_KEY_PREFIX:$userSeq:$rollingPaperId"
    }
}
