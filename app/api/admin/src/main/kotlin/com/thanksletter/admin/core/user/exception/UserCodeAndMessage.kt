package com.thanksletter.admin.core.user.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class UserCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    INVALID_LOGIN_STATE(
        code = 400,
        message = "로그인 요청이 만료되었거나 올바르지 않습니다. 다시 로그인해 주세요."
    ),
    WITHDRAWN_USER(
        code = 403,
        message = "탈퇴한 계정으로는 로그인할 수 없습니다."
    ),
    INVALID_SOCIAL_LOGIN_CODE(
        code = 400,
        message = "로그인 정보가 만료되었습니다. 다시 로그인해 주세요."
    ),
    SOCIAL_LOGIN_UNAVAILABLE(
        code = 502,
        message = "간편 로그인 서비스에 일시적인 문제가 있습니다. 잠시 후 다시 시도해 주세요."
    )
}
