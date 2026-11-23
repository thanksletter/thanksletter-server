package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_DELETE_FORBIDDEN
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_FORBIDDEN
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.domain.rollingpaper.RollingPaper
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperPostItCommandService(
    private val rollingPaperQueryRepository: RollingPaperQueryRepository,
    private val rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository
) : RollingPaperPostItCommandUseCase {

    @Transactional
    override fun deleteRollingPaperPostIt(command: RollingPaperPostItDeleteCommand) {
        val postItEntity = findPostItEntityByPostItId(postItId = command.postItId)
        val postIt = postItEntity.toEntity()
        val rollingPaper = findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        val deletable = postIt.isDeletableBy(
            userSeq = command.userSeq,
            rollingPaper = rollingPaper
        )
        if (!deletable) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_DELETE_FORBIDDEN)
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
        val postItEntity = findPostItEntityByPostItId(postItId = command.postItId)
        val postIt = postItEntity.toEntity()
        val rollingPaper = findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        val restorable = postIt.isRestorableBy(
            userSeq = command.userSeq,
            rollingPaper = rollingPaper
        )
        if (!restorable) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_RESTORE_FORBIDDEN)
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

    private fun findPostItEntityByPostItId(postItId: String): RollingPaperPostItJpaEntity {
        val postItEntity = rollingPaperPostItQueryRepository.findByPostItId(postItId = postItId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        return postItEntity
    }

    private fun findRollingPaperBySeq(rollingPaperSeq: Long): RollingPaper {
        val rollingPaperEntity = rollingPaperQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq)
            ?: throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        return rollingPaperEntity.toRollingPaper()
    }
}
