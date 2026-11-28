package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.presentation.request.UserBlockCreateRequest
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import org.springframework.stereotype.Component

@Component
class UserClientValidator {

    companion object {
        private const val MAX_PAGE_SIZE = 50
    }

    fun validateUserBlockCreateRequest(request: UserBlockCreateRequest) {
        val blockedUserSeq = request.blockedUserSeq
        if (blockedUserSeq == null || blockedUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "차단할 사용자가 올바르지 않습니다."
            )
        }
    }

    fun validateBlockedUserSeq(blockedUserSeq: Long) {
        if (blockedUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "차단을 해제할 사용자가 올바르지 않습니다."
            )
        }
    }

    fun validateUserBlockSummariesRequest(cursor: Cursor) {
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
                detailMessage = "한 번에 조회할 수 있는 차단 사용자 수는 1명에서 50명입니다."
            )
        }
    }

    fun validateUserFriendListVisibilityUpdateRequest(request: UserFriendListVisibilityUpdateRequest) {
        if (request.friendListPublic == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "친구 목록 공개 여부를 입력해주세요."
            )
        }
    }

    fun validateUserInvitationAutoFriendUpdateRequest(request: UserInvitationAutoFriendUpdateRequest) {
        if (request.invitationAutoFriend == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "초대 링크 자동 친구 여부를 입력해주세요."
            )
        }
    }
}
