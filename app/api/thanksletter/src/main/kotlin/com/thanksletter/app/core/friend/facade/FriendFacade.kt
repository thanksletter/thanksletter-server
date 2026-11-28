package com.thanksletter.app.core.friend.facade

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class FriendFacade(
    private val friendCommandService: FriendCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val FRIEND_LOCK_KEY_PREFIX = "friend"
    }

    fun deleteFriend(
        tlUser: ThanksLetterUser,
        command: FriendDeleteCommand
    ) {
        val lockKey = createFriendLockKey(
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

    private fun createFriendLockKey(
        userSeq: Long,
        otherUserSeq: Long
    ): String {
        val firstUserSeq = minOf(
            a = userSeq,
            b = otherUserSeq
        )
        val secondUserSeq = maxOf(
            a = userSeq,
            b = otherUserSeq
        )
        return "$FRIEND_LOCK_KEY_PREFIX:$firstUserSeq:$secondUserSeq"
    }
}
