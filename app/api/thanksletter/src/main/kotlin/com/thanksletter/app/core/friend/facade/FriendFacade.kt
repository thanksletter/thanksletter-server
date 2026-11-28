package com.thanksletter.app.core.friend.facade

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class FriendFacade(
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val friendCommandService: FriendCommandUseCase,
    private val lockExecutor: LockExecutor
) {


    fun createFriendRequest(
        tlUser: ThanksLetterUser,
        command: FriendRequestCreateCommand
    ): FriendRequestResult {
        val lockKey = FriendLockKeyGenerator.generate(
            userSeq = tlUser.userSeq,
            otherUserSeq = command.receiverUserSeq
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
            userSeq = tlUser.userSeq,
            otherUserSeq = command.friendUserSeq
        )
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            friendCommandService.deleteFriend(
                tlUser = tlUser,
                command = command
            )
        }
    }

    private fun createFriendRequestLockKey(friendRequestSeq: Long): String {
        val friendRequest = friendRequestQueryService.findFriendRequestEntityByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        val lockKey = FriendLockKeyGenerator.generate(
            userSeq = friendRequest.requesterUserSeq,
            otherUserSeq = friendRequest.receiverUserSeq
        )
        return lockKey
    }
}
