package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItLayoutUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItReportCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_ALREADY_REPORTED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.notification.NotificationType.POST_IT_RECEIVED
import com.thanksletter.domain.user.NicknameShortener
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.ID_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity.Companion.ANONYMOUS_AUTHOR_NAME
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity.Companion.AUTHOR_NAME_MAX_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItReportCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItReportQueryRepository
import java.security.SecureRandom
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperPostItCommandService(
    private val rollingPaperPostItQueryService: RollingPaperPostItQueryUseCase,
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperPostItCommandRepository: RollingPaperPostItCommandRepository,
    private val rollingPaperMemberCommandRepository: RollingPaperMemberCommandRepository,
    private val rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository,
    private val rollingPaperPostItReportCommandRepository: RollingPaperPostItReportCommandRepository,
    private val rollingPaperPostItReportQueryRepository: RollingPaperPostItReportQueryRepository,
    private val userQueryService: UserQueryUseCase,
    private val notificationCommandService: NotificationCommandUseCase,
    private val validator: RollingPaperValidator
) : RollingPaperPostItCommandUseCase {

    companion object {
        private val SECURE_RANDOM = SecureRandom()
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-post-it-create",
        keys = ["userSeq", "rollingPaperId"]
    )
    override fun createRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItCreateCommand
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = command.rollingPaperId)
        validator.validatePostItWriter(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "포스트잇을 작성할 권한이 없습니다."
        )
        return savePostIt(
            tlUser = tlUser,
            rollingPaper = rollingPaper,
            command = command
        )
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper",
        keys = ["rollingPaperId"],
        waitTime = 3
    )
    override fun createSharedRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        command: RollingPaperSharedPostItCreateCommand
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = command.shareToken)
        if (rollingPaper.rollingPaperId != rollingPaperId) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        validator.validateParticipant(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "포스트잇을 작성할 권한이 없습니다."
        )
        return savePostIt(
            tlUser = tlUser,
            rollingPaper = rollingPaper,
            command = command.toPostItCreateCommand(rollingPaperId = rollingPaper.rollingPaperId)
        )
    }

    @Transactional
    override fun updateRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItUpdateCommand
    ) {
        val postItEntity = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = command.postItId)
        if (postItEntity.deleted || postItEntity.isHidden()) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        }
        val postIt = postItEntity.toEntity()
        val rollingPaper = rollingPaperPostItQueryService.findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        if (!postIt.isEditableBy(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "포스트잇을 수정할 권한이 없습니다."
            )
        }
        validator.validateAuthorParticipation(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "포스트잇을 수정할 권한이 없습니다."
        )
        postItEntity.updateContent(
            content = command.content,
            colorCode = command.colorCode,
            displayStyle = command.displayStyle,
            textSize = command.textSize,
            width = command.width,
            height = command.height
        )
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-post-it",
        keys = ["postItId"],
        waitTime = 3
    )
    override fun updateRollingPaperPostItLayout(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItLayoutUpdateCommand
    ) {
        val postItEntity = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = command.postItId)
        if (postItEntity.deleted || postItEntity.isHidden()) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        }
        val postIt = postItEntity.toEntity()
        val rollingPaper = rollingPaperPostItQueryService.findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        val movable = postIt.isMovableBy(
            userSeq = tlUser.userSeq,
            rollingPaper = rollingPaper
        )
        if (!movable) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "포스트잇 배치를 변경할 권한이 없습니다."
            )
        }
        validator.validateAuthorParticipation(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "포스트잇 배치를 변경할 권한이 없습니다."
        )
        postItEntity.updateLayout(
            positionX = command.positionX,
            positionY = command.positionY,
            rotation = command.rotation
        )
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-post-it",
        keys = ["postItId"],
        waitTime = 3
    )
    override fun deleteRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItDeleteCommand
    ) {
        val postItEntity = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = command.postItId)
        val postIt = postItEntity.toEntity()
        val rollingPaper = rollingPaperPostItQueryService.findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        val deletable = postIt.isDeletableBy(
            userSeq = tlUser.userSeq,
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
        postItEntity.delete(
            deleterUserSeq = tlUser.userSeq,
            deletedAt = command.deletedAt
        )
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-post-it",
        keys = ["postItId"],
        waitTime = 3
    )
    override fun restoreRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItRestoreCommand
    ) {
        val postItEntity = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = command.postItId)
        val postIt = postItEntity.toEntity()
        val rollingPaper = rollingPaperPostItQueryService.findRollingPaperBySeq(rollingPaperSeq = postIt.rollingPaperSeq)
        val deletable = postIt.isDeletableBy(
            userSeq = tlUser.userSeq,
            rollingPaper = rollingPaper
        )
        if (!deletable) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "포스트잇을 복구할 권한이 없습니다."
            )
        }
        validator.validateAuthorParticipation(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "포스트잇을 복구할 권한이 없습니다."
        )
        if (!postIt.deleted) {
            return
        }
        if (!postIt.isDeletedBy(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "포스트잇을 복구할 권한이 없습니다."
            )
        }
        if (!postIt.isRestorableAt(restoredAt = command.restoredAt)) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_RESTORE_EXPIRED)
        }
        postItEntity.restore()
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-post-it",
        keys = ["postItId"],
        waitTime = 3
    )
    override fun reportRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItReportCommand
    ) {
        val postItEntity = rollingPaperPostItQueryService.findPostItEntityByPostItId(postItId = command.postItId)
        if (postItEntity.deleted || postItEntity.isHidden()) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        }
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperSeq(rollingPaperSeq = postItEntity.rollingPaperSeq)
        validator.validateParticipant(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "포스트잇을 신고할 권한이 없습니다."
        )
        val postItSeq = postItEntity.seq!!
        val reported = rollingPaperPostItReportQueryRepository.existsByRollingPaperPostItSeqAndReporterUserSeq(
            rollingPaperPostItSeq = postItSeq,
            reporterUserSeq = tlUser.userSeq
        )
        if (reported) {
            throw RollingPaperTypeException.from(codeAndMessage = POST_IT_ALREADY_REPORTED)
        }
        val newPostItReport = command.toEntity(
            rollingPaperPostItSeq = postItSeq,
            reporterUserSeq = tlUser.userSeq
        )
        rollingPaperPostItReportCommandRepository.save(postItReport = newPostItReport)
    }

    private fun savePostIt(
        tlUser: ThanksLetterUser,
        rollingPaper: RollingPaperJpaEntity,
        command: RollingPaperPostItCreateCommand
    ): String {
        joinPersonalRollingPaper(
            tlUser = tlUser,
            rollingPaper = rollingPaper
        )
        val authorName = findAuthorName(
            tlUser = tlUser,
            command = command
        )
        val newPostIt = command.toEntity(
            postItId = generateAlphanumeric(length = ID_LENGTH),
            rollingPaperSeq = rollingPaper.seq!!,
            authorUserSeq = tlUser.userSeq,
            authorName = authorName
        )
        val postIt = rollingPaperPostItCommandRepository.save(postIt = newPostIt)
        notifyPostItReceived(
            tlUser = tlUser,
            rollingPaper = rollingPaper,
            authorName = authorName
        )
        return postIt.postItId
    }

    private fun joinPersonalRollingPaper(
        tlUser: ThanksLetterUser,
        rollingPaper: RollingPaperJpaEntity
    ) {
        if (rollingPaper.isGroup() || rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return
        }
        val member = rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaper.seq!!,
            userSeq = tlUser.userSeq
        )
        if (member == null) {
            val rollingPaperMember = RollingPaperMemberJpaEntity(
                rollingPaperSeq = rollingPaper.seq!!,
                userSeq = tlUser.userSeq
            )
            rollingPaperMemberCommandRepository.save(rollingPaperMember = rollingPaperMember)
            return
        }
        if (member.deleted) {
            member.rejoin()
        }
    }

    private fun findAuthorName(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItCreateCommand
    ): String {
        if (command.anonymous) {
            return ANONYMOUS_AUTHOR_NAME
        }
        if (command.authorName != null) {
            return command.authorName
        }
        val nickname = userQueryService.findNicknameByUserSeq(userSeq = tlUser.userSeq)
        if (nickname == null || nickname.isBlank()) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 작성자 이름을 입력해야 합니다."
            )
        }
        return NicknameShortener.shorten(
            nickname = nickname,
            maxLength = AUTHOR_NAME_MAX_LENGTH
        )
    }

    private fun notifyPostItReceived(
        tlUser: ThanksLetterUser,
        rollingPaper: RollingPaperJpaEntity,
        authorName: String
    ) {
        if (rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return
        }
        val command = NotificationCreateCommand(
            userSeq = rollingPaper.userSeq,
            type = POST_IT_RECEIVED,
            actorUserSeq = tlUser.userSeq,
            actorName = authorName,
            targetId = rollingPaper.rollingPaperId,
            targetTitle = rollingPaper.title
        )
        notificationCommandService.createNotification(command = command)
    }

    private fun generateAlphanumeric(length: Int): String {
        return RandomStringUtils.random(length, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
