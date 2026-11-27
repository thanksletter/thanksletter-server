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
        val postItId = lockExecutor.executeWithLockWithoutWait(key = createPostItCreateLockKey(userSeq = command.userSeq)) {
            rollingPaperPostItCommandService.createRollingPaperPostIt(command = command)
        }
        return postItId
    }

    private fun createPostItCreateLockKey(userSeq: Long): String {
        return "$POST_IT_CREATE_LOCK_KEY_PREFIX:$userSeq"
    }
}
