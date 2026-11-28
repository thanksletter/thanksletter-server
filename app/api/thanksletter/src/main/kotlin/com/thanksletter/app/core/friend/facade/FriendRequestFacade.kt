package com.thanksletter.app.core.friend.facade

import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class FriendRequestFacade(
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val FRIEND_LOCK_KEY_PREFIX = "friend"
    }

    fun createFriendRequest(
        tlUser: ThanksLetterUser,
        command: FriendRequestCreateCommand
    ): FriendRequestResult {
        val lockKey = createFriendLockKey(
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

    private fun createFriendLockKey(
        userSeq: Long,
        otherUserSeq: Long
    ): String {
        val firstUserSeq = minOf(userSeq, otherUserSeq)
        val secondUserSeq = maxOf(userSeq, otherUserSeq)
        return "$FRIEND_LOCK_KEY_PREFIX:$firstUserSeq:$secondUserSeq"
    }
}
