package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class FriendClientValidator {

    companion object {
        private val INVITATION_TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{32}$")
    }

    fun validateFriendRequestCreateRequest(
        request: FriendRequestCreateRequest,
        requestedAt: Instant
    ): FriendRequestCreateCommand {
        val receiverUserSeq = request.receiverUserSeq
        if (receiverUserSeq == null || receiverUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 요청을 받을 사용자가 올바르지 않습니다."
            )
        }
        return FriendRequestCreateCommand(
            receiverUserSeq = receiverUserSeq,
            requestedAt = requestedAt
        )
    }

    fun validateFriendRequestSeq(friendRequestSeq: Long) {
        if (friendRequestSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 요청이 올바르지 않습니다."
            )
        }
    }

    fun validateFriendUserSeq(friendUserSeq: Long) {
        if (friendUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구가 올바르지 않습니다."
            )
        }
    }

    fun validateFriendSummariesRequest(userSeq: Long?) {
        if (userSeq != null && userSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 목록을 조회할 사용자가 올바르지 않습니다."
            )
        }
    }

    fun validateFriendInvitationToken(token: String) {
        if (!INVITATION_TOKEN_PATTERN.matches(input = token)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 초대 링크가 올바르지 않습니다."
            )
        }
    }
}
