package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.command.NotificationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.validator.RollingPaperValidator
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ALREADY_ROLLING_PAPER_MEMBER
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_HANDLED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_SENT
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.notification.NotificationType.ROLLING_PAPER_INVITED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperInvitationCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperInvitationQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperInvitationCommandService(
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val friendQueryService: FriendQueryUseCase,
    private val userQueryService: UserQueryUseCase,
    private val rollingPaperInvitationCommandRepository: RollingPaperInvitationCommandRepository,
    private val rollingPaperInvitationQueryRepository: RollingPaperInvitationQueryRepository,
    private val rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository,
    private val rollingPaperMemberCommandRepository: RollingPaperMemberCommandRepository,
    private val rollingPaperQueryRepository: RollingPaperQueryRepository,
    private val validator: RollingPaperValidator,
    private val notificationCommandService: NotificationCommandUseCase
) : RollingPaperInvitationCommandUseCase {

    companion object {
        private const val INVITATION_CANCEL_FORBIDDEN_MESSAGE = "롤링 페이퍼 초대를 취소할 권한이 없습니다."
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-invitation-answer",
        keys = ["#invitationSeq"]
    )
    @DistributedLock(
        name = "rolling-paper-member-write",
        keys = ["#command.rollingPaperId + ':' + #command.inviteeUserSeq"],
        waitTime = 3
    )
    override fun createRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long?,
        command: RollingPaperInvitationCreateCommand
    ): Long {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = command.rollingPaperId)
        validator.validateMember(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼에 친구를 초대할 권한이 없습니다."
        )
        val friend = friendQueryService.existsActiveFriendBySourceAndTarget(
            source = tlUser.userSeq,
            target = command.inviteeUserSeq
        )
        if (!friend) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "친구만 초대할 수 있습니다."
            )
        }
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = tlUser.userSeq,
            blockedUserSeq = command.inviteeUserSeq
        )
        if (blocked) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "차단한 사람은 초대할 수 없습니다."
            )
        }
        val rollingPaperSeq = rollingPaper.seq!!
        val member = rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = command.inviteeUserSeq
        )
        if (member != null && !member.deleted) {
            throw RollingPaperTypeException.from(codeAndMessage = ALREADY_ROLLING_PAPER_MEMBER)
        }
        if (member != null && member.removedByOwner && !rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "내보낸 멤버는 롤링 페이퍼를 만든 사용자만 다시 초대할 수 있습니다."
            )
        }
        val invitation = rollingPaperInvitationQueryRepository.findByRollingPaperSeqAndInviteeUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            inviteeUserSeq = command.inviteeUserSeq
        )
        if (invitation == null) {
            val inserted = rollingPaperInvitationCommandRepository.insertIgnoringDuplicate(
                rollingPaperSeq = rollingPaperSeq,
                inviterUserSeq = tlUser.userSeq,
                inviteeUserSeq = command.inviteeUserSeq
            )
            if (!inserted) {
                throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_SENT)
            }
            val savedInvitation = rollingPaperInvitationQueryRepository.findByRollingPaperSeqAndInviteeUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                inviteeUserSeq = command.inviteeUserSeq
            )
            notifyRollingPaperInvited(
                tlUser = tlUser,
                rollingPaper = rollingPaper,
                inviteeUserSeq = command.inviteeUserSeq
            )
            return savedInvitation!!.seq!!
        }
        if (invitation.isPending()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_SENT)
        }
        invitation.reinvite(inviterUserSeq = tlUser.userSeq)
        notifyRollingPaperInvited(
            tlUser = tlUser,
            rollingPaper = rollingPaper,
            inviteeUserSeq = command.inviteeUserSeq
        )
        return invitation.seq!!
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-invitation-answer",
        keys = ["#invitationSeq"]
    )
    override fun acceptRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    ) {
        val invitation = findPendingReceivedInvitation(
            tlUser = tlUser,
            invitationSeq = invitationSeq
        )
        val rollingPaper = rollingPaperQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = invitation.rollingPaperSeq)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        val member = rollingPaperMemberQueryRepository.findByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = invitation.rollingPaperSeq,
            userSeq = tlUser.userSeq
        )
        if (member != null && member.removedByOwner && !invitation.isInviter(userSeq = rollingPaper.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "내보낸 멤버는 롤링 페이퍼를 만든 사용자의 초대를 받아야 다시 참여할 수 있습니다."
            )
        }
        invitation.accept()
        if (member != null && invitation.isInviter(userSeq = rollingPaper.userSeq)) {
            member.rejoin()
            return
        }
        if (member != null) {
            rejoinLeftMember(
                rollingPaperSeq = invitation.rollingPaperSeq,
                userSeq = tlUser.userSeq
            )
            return
        }
        rollingPaperMemberCommandRepository.save(
            rollingPaperMember = RollingPaperMemberJpaEntity(
                rollingPaperSeq = invitation.rollingPaperSeq,
                userSeq = tlUser.userSeq
            )
        )
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-invitation-answer",
        keys = ["#invitationSeq"]
    )
    override fun declineRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    ) {
        val invitation = findPendingReceivedInvitation(
            tlUser = tlUser,
            invitationSeq = invitationSeq
        )
        invitation.decline()
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperInvitationSeqByRollingPaperIdAndInviteeUserSeq(
        rollingPaperId: String,
        inviteeUserSeq: Long
    ): Long? {
        return rollingPaperInvitationQueryRepository.findActiveSeqByRollingPaperIdAndInviteeUserSeq(
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = inviteeUserSeq
        )
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperInvitationSeqByShareTokenAndInviteeUserSeq(
        shareToken: String,
        inviteeUserSeq: Long
    ): Long? {
        return rollingPaperInvitationQueryRepository.findActiveSeqByShareTokenAndInviteeUserSeq(
            shareToken = shareToken,
            inviteeUserSeq = inviteeUserSeq
        )
    }

    @Transactional
    @DistributedLock(
        name = "rolling-paper-invitation-answer",
        keys = ["#invitationSeq"]
    )
    override fun cancelRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        invitationSeq: Long?
    ) {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateMember(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = INVITATION_CANCEL_FORBIDDEN_MESSAGE
        )
        val invitation = invitationSeq
            ?.let { rollingPaperInvitationQueryRepository.findActiveBySeq(seq = it) }
            ?.takeIf { it.rollingPaperSeq == rollingPaper.seq }
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_NOT_FOUND)
        val cancelable = invitation.isInviter(userSeq = tlUser.userSeq)
                || rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)
        if (!cancelable) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = INVITATION_CANCEL_FORBIDDEN_MESSAGE
            )
        }
        if (!invitation.isPending()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_HANDLED)
        }
        invitation.cancel()
    }

    private fun findPendingReceivedInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    ): RollingPaperInvitationJpaEntity {
        val invitation = rollingPaperInvitationQueryRepository.findActiveBySeq(seq = invitationSeq)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_NOT_FOUND)
        if (!invitation.isInvitee(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "롤링 페이퍼 초대를 처리할 권한이 없습니다."
            )
        }
        if (!invitation.isPending()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_HANDLED)
        }
        return invitation
    }

    private fun notifyRollingPaperInvited(
        tlUser: ThanksLetterUser,
        rollingPaper: RollingPaperJpaEntity,
        inviteeUserSeq: Long
    ) {
        notificationCommandService.createNotification(
            command = NotificationCreateCommand(
                userSeq = inviteeUserSeq,
                type = ROLLING_PAPER_INVITED,
                actorUserSeq = tlUser.userSeq,
                targetId = rollingPaper.rollingPaperId,
                targetTitle = rollingPaper.title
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
}
