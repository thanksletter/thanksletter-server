package com.thanksletter.app.core.rollingpaper.facade

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class RollingPaperPostItFacade(
    private val rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val POST_IT_CREATE_LOCK_KEY_PREFIX = "rolling-paper-post-it-create"
        private const val SHARED_POST_IT_CREATE_LOCK_KEY_PREFIX = "rolling-paper-shared-post-it-create"
    }

    fun createRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItCreateCommand
    ): String {
        val lockKey = createPostItCreateLockKey(
            userSeq = tlUser.userSeq,
            rollingPaperId = command.rollingPaperId
        )
        val postItId = lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = tlUser,
                command = command
            )
        }
        return postItId
    }

    fun createSharedRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperSharedPostItCreateCommand
    ): String {
        val lockKey = createSharedPostItCreateLockKey(
            userSeq = tlUser.userSeq,
            shareToken = command.shareToken
        )
        val postItId = lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = tlUser,
                command = command
            )
        }
        return postItId
    }

    private fun createPostItCreateLockKey(
        userSeq: Long,
        rollingPaperId: String
    ): String {
        return "$POST_IT_CREATE_LOCK_KEY_PREFIX:$userSeq:$rollingPaperId"
    }

    private fun createSharedPostItCreateLockKey(
        userSeq: Long,
        shareToken: String
    ): String {
        return "$SHARED_POST_IT_CREATE_LOCK_KEY_PREFIX:$userSeq:$shareToken"
    }
}
