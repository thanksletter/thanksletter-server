package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.command.UserBlockCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class UserBlockFacade(
    private val userBlockCommandService: UserBlockCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    fun blockUser(
        tlUser: ThanksLetterUser,
        command: UserBlockCreateCommand
    ) {
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = command.blockedUserSeq
        )
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            userBlockCommandService.blockUser(
                tlUser = tlUser,
                command = command
            )
        }
    }

    fun unblockUserByBlockedUserSeq(
        tlUser: ThanksLetterUser,
        blockedUserSeq: Long
    ) {
        val lockKey = FriendLockKeyGenerator.generate(
            userSeq = tlUser.userSeq,
            otherUserSeq = blockedUserSeq
        )
        lockExecutor.executeWithLockWithoutWait(key = lockKey) {
            userBlockCommandService.unblockUserByBlockedUserSeq(
                tlUser = tlUser,
                blockedUserSeq = blockedUserSeq
            )
        }
    }
}
