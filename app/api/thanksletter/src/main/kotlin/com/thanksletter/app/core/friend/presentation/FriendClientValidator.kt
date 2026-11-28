package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import org.springframework.stereotype.Component

@Component
class FriendClientValidator {

    companion object {
        private const val MAX_PAGE_SIZE = 50
    }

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

    fun validateFriendSummariesRequest(
        userSeq: Long?,
        cursor: Cursor
    ) {
        if (userSeq != null && userSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 목록을 조회할 사용자가 올바르지 않습니다."
            )
        }
        val index = cursor.index
        if (index != null && index <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "다음 페이지 정보가 올바르지 않습니다."
            )
        }
        if (cursor.limit < 1 || MAX_PAGE_SIZE < cursor.limit) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "한 번에 조회할 수 있는 친구 수는 1명에서 50명입니다."
            )
        }
    }

    fun validateFriendRequestSummariesRequest(cursor: Cursor) {
        val index = cursor.index
        if (index != null && index <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "다음 페이지 정보가 올바르지 않습니다."
            )
        }
        if (cursor.limit < 1 || MAX_PAGE_SIZE < cursor.limit) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "한 번에 조회할 수 있는 친구 요청 수는 1개에서 50개입니다."
            )
        }
    }
}
