package com.thanksletter.app.core.friend.facade

import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendInvitationAcceptCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendInvitationDto
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult
import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.dto.command.ShortUrlCreateCommand
import com.thanksletter.domain.shorturl.ShortUrlTargetType.FRIEND_INVITATION
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Component

@Component
class FriendFacade(
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val friendInvitationCommandService: FriendInvitationCommandUseCase,
    private val friendInvitationQueryService: FriendInvitationQueryUseCase,
    private val shortUrlCommandService: ShortUrlCommandUseCase
) {

    fun acceptFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    ) {
        val friendRequest = friendRequestQueryService.findFriendRequestEntityByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        friendRequestCommandService.acceptFriendRequest(
            tlUser = tlUser,
            requesterUserSeq = friendRequest.requesterUserSeq,
            friendRequestSeq = friendRequestSeq
        )
    }

    fun declineFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    ) {
        val friendRequest = friendRequestQueryService.findFriendRequestEntityByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        friendRequestCommandService.declineFriendRequest(
            tlUser = tlUser,
            requesterUserSeq = friendRequest.requesterUserSeq,
            friendRequestSeq = friendRequestSeq
        )
    }

    fun issueFriendInvitation(tlUser: ThanksLetterUser): FriendInvitationDto {
        val token = friendInvitationCommandService.issueFriendInvitation(tlUser = tlUser)
        val command = ShortUrlCreateCommand(
            targetType = FRIEND_INVITATION,
            targetToken = token
        )
        val shortUrl = shortUrlCommandService.createShortUrl(command = command)
        return FriendInvitationDto(
            token = token,
            shortUrl = shortUrl
        )
    }

    fun acceptFriendInvitation(
        tlUser: ThanksLetterUser,
        command: FriendInvitationAcceptCommand
    ): FriendRequestResult {
        val inviterUserSeq = friendInvitationQueryService.findInviterUserSeqByToken(
            tlUser = tlUser,
            token = command.token
        )
        return friendRequestCommandService.createFriendByInvitation(
            tlUser = tlUser,
            inviterUserSeq = inviterUserSeq,
            requestedAt = command.requestedAt
        )
    }
}
