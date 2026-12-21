package com.thanksletter.app.core.rollingpaper.facade

import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperShareFriendDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperShareLinkDto
import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.command.ShortUrlCreateCommand
import com.thanksletter.domain.shorturl.ShortUrlTargetType.ROLLING_PAPER_SHARE
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class RollingPaperFacade(
    private val rollingPaperCommandService: RollingPaperCommandUseCase,
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase,
    private val rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase,
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val shortUrlCommandService: ShortUrlCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX = "rolling-paper-create"
        private const val POST_IT_CREATE_LOCK_KEY_PREFIX = "rolling-paper-post-it-create"
        private const val SHARED_POST_IT_CREATE_LOCK_KEY_PREFIX = "rolling-paper-shared-post-it-create"
        private const val INVITATION_LOCK_KEY_PREFIX = "rolling-paper-invitation"
        private const val INVITATION_ANSWER_LOCK_KEY_PREFIX = "rolling-paper-invitation-answer"
        private const val JOIN_LOCK_KEY_PREFIX = "rolling-paper-join"
    }

    fun createRollingPaper(command: RollingPaperCreateCommand): String {
        return lockExecutor.executeWithLockWithoutWait(key = createRollingPaperCreateLockKey(userSeq = command.userSeq)) {
            rollingPaperCommandService.createRollingPaper(command = command)
        }
    }

    fun issueRollingPaperShareLink(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): RollingPaperShareLinkDto {
        val shareToken = rollingPaperQueryService.findShareTokenByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = tlUser
        )
        return createShareLink(shareToken = shareToken)
    }

    fun reissueRollingPaperShareLink(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): RollingPaperShareLinkDto {
        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = tlUser,
            rollingPaperId = rollingPaperId
        )
        return createShareLink(shareToken = shareToken)
    }

    fun createRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItCreateCommand
    ): String {
        val lockKey = createPostItCreateLockKey(
            userSeq = tlUser.userSeq,
            rollingPaperId = command.rollingPaperId
        )
        return lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = tlUser,
                command = command
            )
        }
    }

    fun createSharedRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperSharedPostItCreateCommand
    ): String {
        val lockKey = createSharedPostItCreateLockKey(
            userSeq = tlUser.userSeq,
            shareToken = command.shareToken
        )
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = command.shareToken)
        return lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = tlUser,
                rollingPaperId = rollingPaper.rollingPaperId,
                command = command
            )
        }
    }

    fun createFriendByShareToken(
        tlUser: ThanksLetterUser,
        shareToken: String
    ): RollingPaperShareFriendDto {
        val owner = rollingPaperQueryService.findShareLinkOwnerByShareToken(shareToken = shareToken)
        if (owner.ownerUserSeq == tlUser.userSeq) {
            return RollingPaperShareFriendDto(
                friendAdded = false,
                ownerNickname = owner.ownerNickname
            )
        }
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = owner.ownerUserSeq
        )
        val friendAdded = lockExecutor.executeWithLock(key = lockKey) {
            friendRequestCommandService.createFriendByShareLink(
                tlUser = tlUser,
                ownerUserSeq = owner.ownerUserSeq
            )
        }
        return RollingPaperShareFriendDto(
            friendAdded = friendAdded,
            ownerNickname = owner.ownerNickname
        )
    }

    fun createRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        command: RollingPaperInvitationCreateCommand
    ): Long {
        val lockKey = createInvitationLockKey(
            rollingPaperId = command.rollingPaperId,
            inviteeUserSeq = command.inviteeUserSeq
        )
        return lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            val invitationSeq = rollingPaperInvitationCommandService.findRollingPaperInvitationSeqByRollingPaperIdAndInviteeUserSeq(
                rollingPaperId = command.rollingPaperId,
                inviteeUserSeq = command.inviteeUserSeq
            )
            executeWithInvitationAnswerLock(invitationSeq = invitationSeq) {
                rollingPaperInvitationCommandService.createRollingPaperInvitation(
                    tlUser = tlUser,
                    command = command
                )
            }
        }
    }

    fun joinRollingPaperByShareToken(
        tlUser: ThanksLetterUser,
        command: RollingPaperJoinCommand
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = command.shareToken)
        val lockKey = createJoinLockKey(
            userSeq = tlUser.userSeq,
            rollingPaperId = rollingPaper.rollingPaperId
        )
        return lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            val invitationSeq = rollingPaperInvitationCommandService.findRollingPaperInvitationSeqByShareTokenAndInviteeUserSeq(
                shareToken = command.shareToken,
                inviteeUserSeq = tlUser.userSeq
            )
            executeWithInvitationAnswerLock(invitationSeq = invitationSeq) {
                rollingPaperCommandService.joinRollingPaperByShareToken(
                    tlUser = tlUser,
                    command = command
                )
            }
        }
    }

    fun acceptRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    ) {
        val lockKey = createInvitationAnswerLockKey(invitationSeq = invitationSeq)
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
                tlUser = tlUser,
                invitationSeq = invitationSeq
            )
        }
    }

    fun declineRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    ) {
        val lockKey = createInvitationAnswerLockKey(invitationSeq = invitationSeq)
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            rollingPaperInvitationCommandService.declineRollingPaperInvitation(
                tlUser = tlUser,
                invitationSeq = invitationSeq
            )
        }
    }

    fun cancelRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        inviteeUserSeq: Long
    ) {
        val invitationSeq = rollingPaperInvitationCommandService.findRollingPaperInvitationSeqByRollingPaperIdAndInviteeUserSeq(
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = inviteeUserSeq
        )
        executeWithInvitationAnswerLock(invitationSeq = invitationSeq) {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = tlUser,
                rollingPaperId = rollingPaperId,
                invitationSeq = invitationSeq
            )
        }
    }

    private fun <T> executeWithInvitationAnswerLock(
        invitationSeq: Long?,
        task: () -> T
    ): T {
        if (invitationSeq == null) {
            return task()
        }
        return lockExecutor.executeWithLockWithoutWait(
            key = createInvitationAnswerLockKey(invitationSeq = invitationSeq),
            task = task
        )
    }

    private fun createShareLink(shareToken: String): RollingPaperShareLinkDto {
        val shortUrl = shortUrlCommandService.createShortUrl(
            command = ShortUrlCreateCommand(
                targetType = ROLLING_PAPER_SHARE,
                targetToken = shareToken
            )
        )
        return RollingPaperShareLinkDto(
            shareToken = shareToken,
            shortUrl = shortUrl
        )
    }

    private fun createRollingPaperCreateLockKey(userSeq: Long): String {
        return "$ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX:$userSeq"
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

    private fun createInvitationLockKey(
        rollingPaperId: String,
        inviteeUserSeq: Long
    ): String {
        return "$INVITATION_LOCK_KEY_PREFIX:$rollingPaperId:$inviteeUserSeq"
    }

    private fun createJoinLockKey(
        userSeq: Long,
        rollingPaperId: String
    ): String {
        return "$JOIN_LOCK_KEY_PREFIX:$userSeq:$rollingPaperId"
    }

    private fun createInvitationAnswerLockKey(invitationSeq: Long): String {
        return "$INVITATION_ANSWER_LOCK_KEY_PREFIX:$invitationSeq"
    }
}
