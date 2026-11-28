package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserCommandService(
    private val userQueryRepository: UserQueryRepository
) : UserCommandUseCase {

    @Transactional
    override fun updateFriendListVisibility(
        tlUser: ThanksLetterUser,
        command: UserFriendListVisibilityUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        user.updateFriendListPublic(friendListPublic = command.friendListPublic)
    }

    @Transactional
    override fun updateInvitationAutoFriend(
        tlUser: ThanksLetterUser,
        command: UserInvitationAutoFriendUpdateCommand
    ) {
        val user = userQueryRepository.findActiveByUserSeq(userSeq = tlUser.userSeq)
            ?: throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        user.updateInvitationAutoFriend(invitationAutoFriend = command.invitationAutoFriend)
    }
}
