package com.thanksletter.app.core.rollingpaper.facade

import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperInvitationCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperShareFriendDto
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperShareLinkDto
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.dto.command.ShortUrlCreateCommand
import com.thanksletter.domain.shorturl.ShortUrlTargetType.ROLLING_PAPER_SHARE
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import org.springframework.stereotype.Component

@Component
class RollingPaperFacade(
    private val rollingPaperCommandService: RollingPaperCommandUseCase,
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase,
    private val rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase,
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val shortUrlCommandService: ShortUrlCommandUseCase
) {

    @DistributedLock(
        name = "rolling-paper-create",
        keys = ["userSeq"]
    )
    fun createRollingPaper(command: RollingPaperCreateCommand): String {
        return rollingPaperCommandService.createRollingPaper(command = command)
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

    @DistributedLock(
        name = "rolling-paper-post-it-create",
        keys = ["userSeq", "rollingPaperId"]
    )
    fun createRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItCreateCommand
    ): String {
        return rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = tlUser,
            command = command
        )
    }

    @DistributedLock(
        name = "rolling-paper-shared-post-it-create",
        keys = ["userSeq", "shareToken"],
        leaseTime = 10
    )
    fun createSharedRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperSharedPostItCreateCommand
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = command.shareToken)
        return rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = tlUser,
            rollingPaperId = rollingPaper.rollingPaperId,
            command = command
        )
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
        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = tlUser,
            ownerUserSeq = owner.ownerUserSeq
        )
        return RollingPaperShareFriendDto(
            friendAdded = friendAdded,
            ownerNickname = owner.ownerNickname
        )
    }

    fun createRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        command: RollingPaperInvitationCreateCommand
    ): Long {
        return rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = tlUser,
            command = command
        )
    }

    fun joinRollingPaperByShareToken(
        tlUser: ThanksLetterUser,
        command: RollingPaperJoinCommand
    ): String {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByShareToken(shareToken = command.shareToken)
        return rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = tlUser,
            rollingPaperId = rollingPaper.rollingPaperId,
            command = command
        )
    }

    fun acceptRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    ) {
        val rollingPaperId = rollingPaperInvitationCommandService.findRollingPaperIdByInvitationSeq(invitationSeq = invitationSeq)
        rollingPaperInvitationCommandService.acceptRollingPaperInvitation(
            tlUser = tlUser,
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )
    }

    fun declineRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    ) {
        val rollingPaperId = rollingPaperInvitationCommandService.findRollingPaperIdByInvitationSeq(invitationSeq = invitationSeq)
        rollingPaperInvitationCommandService.declineRollingPaperInvitation(
            tlUser = tlUser,
            rollingPaperId = rollingPaperId,
            invitationSeq = invitationSeq
        )
    }

    fun cancelRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        inviteeUserSeq: Long
    ) {
        rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
            tlUser = tlUser,
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = inviteeUserSeq
        )
    }

    private fun createShareLink(shareToken: String): RollingPaperShareLinkDto {
        val command = ShortUrlCreateCommand(
            targetType = ROLLING_PAPER_SHARE,
            targetToken = shareToken
        )
        val shortUrl = shortUrlCommandService.createShortUrl(command = command)
        return RollingPaperShareLinkDto(
            shareToken = shareToken,
            shortUrl = shortUrl
        )
    }
}
