package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.PersonalRollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDeletedDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperMemberLeftDto
import com.thanksletter.app.core.rollingpaper.application.validator.RollingPaperValidator
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_JOIN_LOCKED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_MISMATCH
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperPasswordMismatchException
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy
import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.ID_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.SHARE_TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperInvitationQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPasswordFailureCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPasswordFailureQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.context.ApplicationEventPublisher
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperCommandService(
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperQueryRepository: RollingPaperQueryRepository,
    private val rollingPaperCommandRepository: RollingPaperCommandRepository,
    private val rollingPaperMemberCommandRepository: RollingPaperMemberCommandRepository,
    private val rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository,
    private val rollingPaperInvitationQueryRepository: RollingPaperInvitationQueryRepository,
    private val rollingPaperPasswordFailureCommandRepository: RollingPaperPasswordFailureCommandRepository,
    private val rollingPaperPasswordFailureQueryRepository: RollingPaperPasswordFailureQueryRepository,
    private val passwordEncoder: PasswordEncoder,
    private val validator: RollingPaperValidator,
    private val eventPublisher: ApplicationEventPublisher
) : RollingPaperCommandUseCase {

    companion object {
        private val SECURE_RANDOM = SecureRandom()
    }

    @Transactional
    override fun createRollingPaper(command: RollingPaperCreateCommand): String {
        if (command.paperType == PERSONAL && rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = command.userSeq) != null) {
            throw RollingPaperTypeException.from(codeAndMessage = PERSONAL_ROLLING_PAPER_ALREADY_EXISTS)
        }
        val newRollingPaper = command.toEntity(
            rollingPaperId = generateAlphanumeric(length = ID_LENGTH),
            shareToken = generateAlphanumeric(length = SHARE_TOKEN_LENGTH),
            passwordHash = command.password?.let { passwordEncoder.encode(it) }
        )
        val rollingPaper = rollingPaperCommandRepository.save(rollingPaper = newRollingPaper)
        if (rollingPaper.isGroup()) {
            rollingPaperMemberCommandRepository.save(
                rollingPaperMember = RollingPaperMemberJpaEntity(
                    rollingPaperSeq = rollingPaper.seq!!,
                    userSeq = command.userSeq
                )
            )
        }
        return rollingPaper.rollingPaperId
    }

    @Transactional
    override fun createPersonalRollingPaperIfAbsent(command: PersonalRollingPaperCreateCommand) {
        if (rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = command.userSeq) != null) {
            return
        }
        createRollingPaper(command = command.toRollingPaperCreateCommand())
    }

    @Transactional
    override fun updateRollingPaper(
        tlUser: ThanksLetterUser,
        command: RollingPaperUpdateCommand
    ) {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = command.rollingPaperId)
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼를 수정할 권한이 없습니다."
        )
        rollingPaper.update(
            title = command.title,
            description = command.description,
            backgroundColor = command.backgroundColor,
            backgroundPattern = command.backgroundPattern
        )
    }

    @Transactional
    override fun updateRollingPaperLinkStatus(
        tlUser: ThanksLetterUser,
        command: RollingPaperLinkStatusUpdateCommand
    ) {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = command.rollingPaperId)
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "공유 링크 공개 상태를 변경할 권한이 없습니다."
        )
        rollingPaper.updateLinkStatus(linkStatus = command.linkStatus)
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-write",
        keys = ["#rollingPaperId"],
        waitTime = 3
    )
    override fun reissueRollingPaperShareToken(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = rollingPaperId)
        if (rollingPaper.deleted) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "공유 링크를 재발급할 권한이 없습니다."
        )
        val shareToken = generateAlphanumeric(length = SHARE_TOKEN_LENGTH)
        rollingPaper.updateShareToken(shareToken = shareToken)
        return shareToken
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-write",
        keys = ["#command.rollingPaperId"],
        waitTime = 3
    )
    override fun deleteRollingPaper(
        tlUser: ThanksLetterUser,
        command: RollingPaperDeleteCommand
    ) {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = command.rollingPaperId)
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼를 삭제할 권한이 없습니다."
        )
        if (!rollingPaper.isGroup()) {
            throw RollingPaperTypeException.from(codeAndMessage = PERSONAL_ROLLING_PAPER_UNDELETABLE)
        }
        if (rollingPaper.deleted) {
            return
        }
        rollingPaper.updateDeletedStatus(
            deleted = true,
            deletedAt = command.deletedAt
        )
        eventPublisher.publishEvent(RollingPaperDeletedDto(rollingPaperId = rollingPaper.rollingPaperId))
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-write",
        keys = ["#command.rollingPaperId"],
        waitTime = 3
    )
    override fun restoreRollingPaper(
        tlUser: ThanksLetterUser,
        command: RollingPaperRestoreCommand
    ) {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = command.rollingPaperId)
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼를 복구할 권한이 없습니다."
        )
        if (!rollingPaper.deleted) {
            return
        }
        if (!rollingPaper.isRestorableAt(restoredAt = command.restoredAt)) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_RESTORE_EXPIRED)
        }
        rollingPaper.updateDeletedStatus(
            deleted = false,
            deletedAt = null
        )
    }

    @Transactional(noRollbackFor = [RollingPaperPasswordMismatchException::class])
    @DistributedLock(
        name = "rolling-paper-join",
        keys = ["#tlUser.userSeq + ':' + #rollingPaperId"]
    )
    @DistributedLock(
        name = "rolling-paper-invitation-answer",
        keys = ["#invitationSeq"]
    )
    @DistributedLock(
        name = "rolling-paper-member-write",
        keys = ["#rollingPaperId + ':' + #tlUser.userSeq"],
        waitTime = 3
    )
    override fun joinRollingPaperByShareToken(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        invitationSeq: Long?,
        command: RollingPaperJoinCommand
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = command.shareToken)
        if (rollingPaper.rollingPaperId != rollingPaperId || !rollingPaper.isGroup()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        val rollingPaperSeq = rollingPaper.seq!!
        val member = rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = tlUser.userSeq
        )
        if (member != null && !member.deleted) {
            return rollingPaper.rollingPaperId
        }
        if (rollingPaper.isLinkClosed()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        validator.validateNotDeletedFriend(
            ownerUserSeq = rollingPaper.userSeq,
            visitorUserSeq = tlUser.userSeq
        )
        if (member != null && member.removedByOwner) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "내보낸 멤버는 롤링 페이퍼를 만든 사용자의 초대를 받아야 다시 참여할 수 있습니다."
            )
        }
        validateJoinPassword(
            tlUser = tlUser,
            rollingPaper = rollingPaper,
            command = command
        )
        if (member != null) {
            rejoinLeftMember(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = tlUser.userSeq
            )
        } else {
            rollingPaperMemberCommandRepository.save(
                rollingPaperMember = RollingPaperMemberJpaEntity(
                    rollingPaperSeq = rollingPaperSeq,
                    userSeq = tlUser.userSeq
                )
            )
        }
        val invitation = rollingPaperInvitationQueryRepository.findByRollingPaperSeqAndInviteeUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = tlUser.userSeq
        )
        if (invitation != null && invitation.isPending()) {
            invitation.accept()
        }
        return rollingPaper.rollingPaperId
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-member-write",
        keys = ["#rollingPaperId + ':' + #tlUser.userSeq"],
        waitTime = 3
    )
    override fun leaveRollingPaper(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ) {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        if (rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "롤링 페이퍼를 만든 사용자는 나갈 수 없습니다."
            )
        }
        val member = rollingPaperMemberQueryRepository.findActiveByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaper.seq!!,
            userSeq = tlUser.userSeq
        ) ?: throw CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 나갈 권한이 없습니다."
        )
        member.leave()
        eventPublisher.publishEvent(
            RollingPaperMemberLeftDto(
                rollingPaperId = rollingPaper.rollingPaperId,
                userSeq = tlUser.userSeq
            )
        )
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-member-write",
        keys = ["#rollingPaperId + ':' + #memberUserSeq"],
        waitTime = 3
    )
    override fun removeRollingPaperMember(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        memberUserSeq: Long
    ) {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼 멤버를 내보낼 권한이 없습니다."
        )
        if (rollingPaper.isOwnedBy(userSeq = memberUserSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "롤링 페이퍼를 만든 사용자는 내보낼 수 없습니다."
            )
        }
        val member = rollingPaperMemberQueryRepository.findActiveByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaper.seq!!,
            userSeq = memberUserSeq
        ) ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_MEMBER_NOT_FOUND)
        if (rollingPaper.isGroup()) {
            member.removeByOwner()
            cancelPendingInvitation(
                rollingPaperSeq = rollingPaper.seq!!,
                inviteeUserSeq = memberUserSeq
            )
        } else {
            member.leave()
        }
        eventPublisher.publishEvent(
            RollingPaperMemberLeftDto(
                rollingPaperId = rollingPaper.rollingPaperId,
                userSeq = memberUserSeq
            )
        )
    }

    private fun rejoinLeftMember(
        rollingPaperSeq: Long,
        userSeq: Long
    ) {
        val rejoinedCount = rollingPaperMemberCommandRepository.rejoinLeftMemberByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = userSeq
        )
        if (rejoinedCount == 0L) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "내보낸 멤버는 롤링 페이퍼를 만든 사용자의 초대를 받아야 다시 참여할 수 있습니다."
            )
        }
    }

    private fun validateJoinPassword(
        tlUser: ThanksLetterUser,
        rollingPaper: RollingPaperJpaEntity,
        command: RollingPaperJoinCommand
    ) {
        val passwordHash = rollingPaper.passwordHash ?: return
        val rollingPaperSeq = rollingPaper.seq!!
        val joinedAt = command.joinedAt.truncatedTo(SECONDS)
        val lockedUntil = rollingPaperPasswordFailureQueryRepository.findLockedUntilByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = tlUser.userSeq
        )
        val locked = RollingPaperJoinLockPolicy.isLocked(
            lockedUntil = lockedUntil?.toInstant(UTC),
            now = joinedAt
        )
        if (locked) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_JOIN_LOCKED)
        }
        if (command.password == null) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_PASSWORD_MISMATCH)
        }
        if (!passwordEncoder.matches(command.password, passwordHash)) {
            recordPasswordFailure(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = tlUser.userSeq,
                failedAt = joinedAt
            )
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_PASSWORD_MISMATCH)
        }
        val lockedAttemptCount = rollingPaperPasswordFailureCommandRepository.updateLockedAttemptAtByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = tlUser.userSeq,
            attemptedAt = LocalDateTime.ofInstant(joinedAt, UTC)
        )
        if (lockedAttemptCount > 0) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_JOIN_LOCKED)
        }
        rollingPaperPasswordFailureCommandRepository.resetFailedAttemptCountByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = tlUser.userSeq,
            resetAt = LocalDateTime.ofInstant(joinedAt, UTC)
        )
    }

    private fun recordPasswordFailure(
        rollingPaperSeq: Long,
        userSeq: Long,
        failedAt: Instant
    ) {
        val lockedUntil = RollingPaperJoinLockPolicy.calculateLockedUntil(now = failedAt)
        rollingPaperPasswordFailureCommandRepository.increaseFailedAttemptCountByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = userSeq,
            failedAt = LocalDateTime.ofInstant(failedAt, UTC)
        )
        rollingPaperPasswordFailureCommandRepository.lockByRollingPaperSeqAndUserSeqAndMaxFailedAttempts(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = userSeq,
            maxFailedAttempts = MAX_FAILED_ATTEMPTS,
            lockedUntil = LocalDateTime.ofInstant(lockedUntil, UTC),
            lockedAt = LocalDateTime.ofInstant(failedAt, UTC)
        )
    }

    private fun cancelPendingInvitation(
        rollingPaperSeq: Long,
        inviteeUserSeq: Long
    ) {
        val invitation = rollingPaperInvitationQueryRepository.findByRollingPaperSeqAndInviteeUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = inviteeUserSeq
        )
        if (invitation != null && invitation.isPending()) {
            invitation.cancel()
        }
    }

    private fun generateAlphanumeric(length: Int): String {
        return RandomStringUtils.random(length, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
