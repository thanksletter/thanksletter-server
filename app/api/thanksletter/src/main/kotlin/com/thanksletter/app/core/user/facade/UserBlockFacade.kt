package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import org.springframework.stereotype.Component

@Component
class UserBlockFacade(
    private val userBlockCommandService: UserBlockCommandUseCase
) {

    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "blockedUserSeq"],
        sorted = true
    )
    fun blockUser(
        tlUser: ThanksLetterUser,
        command: UserBlockCreateCommand
    ) {
        userBlockCommandService.blockUser(
            tlUser = tlUser,
            command = command
        )
    }

    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "blockedUserSeq"],
        sorted = true
    )
    fun unblockUserByBlockedUserSeq(
        tlUser: ThanksLetterUser,
        blockedUserSeq: Long
    ) {
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = tlUser,
            blockedUserSeq = blockedUserSeq
        )
    }
}
