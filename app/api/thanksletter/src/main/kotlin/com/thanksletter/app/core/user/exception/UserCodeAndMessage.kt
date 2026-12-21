package com.thanksletter.app.core.user.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class UserCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    INVALID_LOGIN_STATE(
        code = 400,
        message = "로그인 요청이 올바르지 않습니다. 다시 로그인해 주세요."
    ),
    INVALID_SOCIAL_LOGIN_CODE(
        code = 400,
        message = "카카오 로그인 정보가 올바르지 않습니다. 다시 로그인해 주세요."
    ),
    SOCIAL_NICKNAME_REQUIRED(
        code = 400,
        message = "카카오 닉네임 제공에 동의해야 가입할 수 있습니다."
    ),
    LOGIN_REQUIRED(
        code = 401,
        message = "로그인이 필요합니다."
    ),
    UNDER_14_USER(
        code = 403,
        message = "만 14세 미만은 이용할 수 없습니다."
    ),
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
    ),
    ALREADY_AGREED_TERMS_USER(
        code = 409,
        message = "이미 약관에 동의한 사용자입니다."
    ),
    USER_UID_GENERATION_FAILED(
        code = 503,
        message = "가입이 잠시 몰리고 있습니다. 잠시 후 다시 시도해 주세요."
    ),
    SOCIAL_LOGIN_UNAVAILABLE(
        code = 502,
        message = "카카오 로그인에 문제가 있습니다. 잠시 후 다시 시도해 주세요."
    )
}
