package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Component

@Component
class UserWithdrawalFacade(
    private val userCommandService: UserCommandUseCase,
    private val friendCommandService: FriendCommandUseCase,
    private val tokenCommandService: TokenCommandUseCase
) {

    fun withdrawUser(tlUser: ThanksLetterUser) {
        userCommandService.withdrawUser(tlUser = tlUser)
        friendCommandService.deleteFriendMemosBySource(source = tlUser.userSeq)
        friendCommandService.deleteFriendMemosByTarget(target = tlUser.userSeq)
        tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = tlUser.userSeq)
    }
}
