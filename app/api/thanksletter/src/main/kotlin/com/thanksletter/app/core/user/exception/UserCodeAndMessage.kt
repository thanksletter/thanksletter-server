package com.thanksletter.app.core.user.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class UserCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    USER_NOT_FOUND(
        code = 404,
        message = "사용자를 찾을 수 없습니다."
    ),
    USER_BLOCK_NOT_FOUND(
        code = 404,
        message = "차단한 사용자가 아닙니다."
    ),
    ALREADY_BLOCKED_USER(
        code = 409,
        message = "이미 차단한 사용자입니다."
    )
}
