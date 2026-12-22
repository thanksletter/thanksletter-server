package com.thanksletter.app.core.friend.facade

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.command.FriendInvitationAcceptCommand
import com.thanksletter.app.core.friend.application.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendInvitationDto
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.command.ShortUrlCreateCommand
import com.thanksletter.domain.shorturl.ShortUrlTargetType.FRIEND_INVITATION
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import org.springframework.stereotype.Component

@Component
class FriendFacade(
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val friendCommandService: FriendCommandUseCase,
    private val friendInvitationCommandService: FriendInvitationCommandUseCase,
    private val friendInvitationQueryService: FriendInvitationQueryUseCase,
    private val shortUrlCommandService: ShortUrlCommandUseCase
) {

    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #command.receiverUserSeq)"]
    )
    fun createFriendRequest(
        tlUser: ThanksLetterUser,
        command: FriendRequestCreateCommand
    ): FriendRequestResult {
        return friendRequestCommandService.createFriendRequest(
            tlUser = tlUser,
            command = command
        )
    }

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

    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #command.friendUserSeq)"]
    )
    fun deleteFriend(
        tlUser: ThanksLetterUser,
        command: FriendDeleteCommand
    ) {
        friendCommandService.deleteFriend(
            tlUser = tlUser,
            command = command
        )
    }

    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #command.friendUserSeq)"]
    )
    fun updateFriendMemo(
        tlUser: ThanksLetterUser,
        command: FriendMemoUpdateCommand
    ) {
        friendCommandService.updateFriendMemo(
            tlUser = tlUser,
            command = command
        )
    }

    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #friendUserSeq)"]
    )
    fun deleteFriendMemoByFriendUserSeq(
        tlUser: ThanksLetterUser,
        friendUserSeq: Long
    ) {
        friendCommandService.deleteFriendMemoByFriendUserSeq(
            tlUser = tlUser,
            friendUserSeq = friendUserSeq
        )
    }

    fun issueFriendInvitation(tlUser: ThanksLetterUser): FriendInvitationDto {
        val token = friendInvitationCommandService.issueFriendInvitation(tlUser = tlUser)
        val shortUrl = shortUrlCommandService.createShortUrl(
            command = ShortUrlCreateCommand(
                targetType = FRIEND_INVITATION,
                targetToken = token
            )
        )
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
