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
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_MISMATCH
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.ID_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.SHARE_TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperHiddenJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperHiddenCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperHiddenQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperInvitationQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import java.security.SecureRandom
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
    private val rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository,
    private val rollingPaperHiddenCommandRepository: RollingPaperHiddenCommandRepository,
    private val rollingPaperHiddenQueryRepository: RollingPaperHiddenQueryRepository,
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

    @Transactional
    override fun joinRollingPaperByShareToken(
        tlUser: ThanksLetterUser,
        command: RollingPaperJoinCommand
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = command.shareToken)
        if (!rollingPaper.isGroup()) {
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
        val passwordHash = rollingPaper.passwordHash
        if (passwordHash != null && (command.password == null || !passwordEncoder.matches(command.password, passwordHash))) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_PASSWORD_MISMATCH)
        }
        if (member != null) {
            member.rejoin()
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
        )
        if (member != null) {
            member.leave()
            eventPublisher.publishEvent(
                RollingPaperMemberLeftDto(
                    rollingPaperId = rollingPaper.rollingPaperId,
                    userSeq = tlUser.userSeq
                )
            )
            return
        }
        val authored = !rollingPaper.isGroup() && rollingPaperPostItQueryRepository.existsActiveByRollingPaperSeqAndAuthorUserSeq(
            rollingPaperSeq = rollingPaper.seq!!,
            authorUserSeq = tlUser.userSeq
        )
        if (!authored) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "롤링 페이퍼를 나갈 권한이 없습니다."
            )
        }
        hideRollingPaper(
            rollingPaperSeq = rollingPaper.seq!!,
            userSeq = tlUser.userSeq
        )
    }

    private fun hideRollingPaper(
        rollingPaperSeq: Long,
        userSeq: Long
    ) {
        val hidden = rollingPaperHiddenQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = userSeq
        )
        if (hidden != null) {
            return
        }
        rollingPaperHiddenCommandRepository.save(
            rollingPaperHidden = RollingPaperHiddenJpaEntity(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = userSeq
            )
        )
    }

    @Transactional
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
        member.leave()
        eventPublisher.publishEvent(
            RollingPaperMemberLeftDto(
                rollingPaperId = rollingPaper.rollingPaperId,
                userSeq = memberUserSeq
            )
        )
    }

    private fun generateAlphanumeric(length: Int): String {
        return RandomStringUtils.random(length, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
