package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import org.springframework.stereotype.Component

@Component
class FriendClientValidator {

    fun validateFriendRequestCreateRequest(request: FriendRequestCreateRequest) {
        val receiverUserSeq = request.receiverUserSeq
        if (receiverUserSeq == null || receiverUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 요청을 받을 사용자가 올바르지 않습니다."
            )
        }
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
}
