package com.thanksletter.app.core.friend.facade

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendInvitationDto
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.command.ShortUrlCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType.FRIEND_INVITATION
import org.springframework.stereotype.Component

@Component
class FriendFacade(
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val friendCommandService: FriendCommandUseCase,
    private val friendInvitationCommandService: FriendInvitationCommandUseCase,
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
        val result = lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendRequestCommandService.createFriendRequest(
                tlUser = tlUser,
                command = command
            )
        }
        return result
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
        val friendInvitation = FriendInvitationDto(
            token = token,
            shortUrl = shortUrl
        )
        return friendInvitation
    }

    private fun createFriendRequestLockKey(friendRequestSeq: Long): String {
        val friendRequest = friendRequestQueryService.findFriendRequestEntityByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        val lockKey = FriendLockKeyGenerator.generate(
            source = friendRequest.requesterUserSeq,
            target = friendRequest.receiverUserSeq
        )
        return lockKey
    }
}
