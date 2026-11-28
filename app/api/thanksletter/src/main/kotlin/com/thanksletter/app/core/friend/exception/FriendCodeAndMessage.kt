package com.thanksletter.app.core.friend.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class FriendCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    FRIEND_USER_NOT_FOUND(
        code = 404,
        message = "사용자를 찾을 수 없습니다."
    ),
    FRIEND_REQUEST_NOT_FOUND(
        code = 404,
        message = "친구 요청을 찾을 수 없습니다."
    ),
    FRIEND_NOT_FOUND(
        code = 404,
        message = "친구를 찾을 수 없습니다."
    ),
    ALREADY_FRIEND(
        code = 409,
        message = "이미 친구입니다."
    ),
    FRIEND_REQUEST_ALREADY_SENT(
        code = 409,
        message = "이미 친구 요청을 보냈습니다."
    ),
    FRIEND_REQUEST_ALREADY_HANDLED(
        code = 409,
        message = "이미 처리한 친구 요청입니다."
    )
}
