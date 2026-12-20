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
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class FriendFacade(
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val friendCommandService: FriendCommandUseCase,
    private val friendInvitationCommandService: FriendInvitationCommandUseCase,
    private val friendInvitationQueryService: FriendInvitationQueryUseCase,
    private val shortUrlCommandService: ShortUrlCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val FRIEND_INVITATION_LOCK_KEY_PREFIX = "friend-invitation"
    }

    fun createFriendRequest(
        tlUser: ThanksLetterUser,
        command: FriendRequestCreateCommand
    ): FriendRequestResult {
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = command.receiverUserSeq
        )
        return lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendRequestCommandService.createFriendRequest(
                tlUser = tlUser,
                command = command
            )
        }
    }

    fun acceptFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    ) {
        val lockKey = createFriendRequestLockKey(friendRequestSeq = friendRequestSeq)
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendRequestCommandService.acceptFriendRequest(
                tlUser = tlUser,
                friendRequestSeq = friendRequestSeq
            )
        }
    }

    fun declineFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    ) {
        val lockKey = createFriendRequestLockKey(friendRequestSeq = friendRequestSeq)
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendRequestCommandService.declineFriendRequest(
                tlUser = tlUser,
                friendRequestSeq = friendRequestSeq
            )
        }
    }

    fun deleteFriend(
        tlUser: ThanksLetterUser,
        command: FriendDeleteCommand
    ) {
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = command.friendUserSeq
        )
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendCommandService.deleteFriend(
                tlUser = tlUser,
                command = command
            )
        }
    }

    fun updateFriendMemo(
        tlUser: ThanksLetterUser,
        command: FriendMemoUpdateCommand
    ) {
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = command.friendUserSeq
        )
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendCommandService.updateFriendMemo(
                tlUser = tlUser,
                command = command
            )
        }
    }

    fun deleteFriendMemoByFriendUserSeq(
        tlUser: ThanksLetterUser,
        friendUserSeq: Long
    ) {
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = friendUserSeq
        )
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendCommandService.deleteFriendMemoByFriendUserSeq(
                tlUser = tlUser,
                friendUserSeq = friendUserSeq
            )
        }
    }

    fun issueFriendInvitation(tlUser: ThanksLetterUser): FriendInvitationDto {
        val lockKey = "$FRIEND_INVITATION_LOCK_KEY_PREFIX:${tlUser.userSeq}"
        val token = lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendInvitationCommandService.issueFriendInvitation(tlUser = tlUser)
        }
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
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = inviterUserSeq
        )
        return lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendRequestCommandService.createFriendByInvitation(
                tlUser = tlUser,
                inviterUserSeq = inviterUserSeq,
                requestedAt = command.requestedAt
            )
        }
    }

    private fun createFriendRequestLockKey(friendRequestSeq: Long): String {
        val friendRequest = friendRequestQueryService.findFriendRequestEntityByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        return FriendLockKeyGenerator.generate(
            source = friendRequest.requesterUserSeq,
            target = friendRequest.receiverUserSeq
        )
    }
}
