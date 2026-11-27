package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperPostItCommandService(
    private val rollingPaperPostItQueryService: RollingPaperPostItQueryUseCase
) : RollingPaperPostItCommandUseCase {

    @Transactional
    override fun deleteRollingPaperPostIt(command: RollingPaperPostItDeleteCommand) {
        val postItEntity = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = command.postItId)
        val postIt = postItEntity.toEntity()
        val rollingPaper = rollingPaperPostItQueryService.findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        val deletable = postIt.isDeletableBy(
            userSeq = command.userSeq,
            rollingPaper = rollingPaper
        )
        if (!deletable) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "포스트잇을 삭제할 권한이 없습니다."
            )
        }
        if (postIt.deleted) {
            return
        }
        postItEntity.updateDeletedStatus(
            deleted = true,
            deletedAt = command.deletedAt
        )
    }

    @Transactional
    override fun restoreRollingPaperPostIt(command: RollingPaperPostItRestoreCommand) {
        val postItEntity = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = command.postItId)
        val postIt = postItEntity.toEntity()
        val rollingPaper = rollingPaperPostItQueryService.findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        val restorable = postIt.isRestorableBy(
            userSeq = command.userSeq,
            rollingPaper = rollingPaper
        )
        if (!restorable) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "포스트잇을 복구할 권한이 없습니다."
            )
        }
        if (!postIt.deleted) {
            return
        }
        if (!postIt.isRestorableAt(restoredAt = command.restoredAt)) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_RESTORE_EXPIRED)
        }
        postItEntity.updateDeletedStatus(
            deleted = false,
            deletedAt = null
        )
    }
}
