package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.dto.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.presentation.request.FriendMemoUpdateRequest
import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity.Companion.MEMO_MAX_LENGTH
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

    fun validateFriendMemoUpdateRequest(
        friendUserSeq: Long,
        request: FriendMemoUpdateRequest
    ): FriendMemoUpdateCommand {
        validateFriendUserSeq(friendUserSeq = friendUserSeq)
        val memo = request.memo?.trim()
        if (memo.isNullOrEmpty() || MEMO_MAX_LENGTH < memo.codePointCount(0, memo.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 메모는 1자 이상 ${MEMO_MAX_LENGTH}자 이하로 입력해주세요."
            )
        }
        return FriendMemoUpdateCommand(
            friendUserSeq = friendUserSeq,
            memo = memo
        )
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
