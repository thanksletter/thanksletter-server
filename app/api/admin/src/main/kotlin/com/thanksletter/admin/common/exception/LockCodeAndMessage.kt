package com.thanksletter.admin.common.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class LockCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    REQUEST_IN_PROGRESS(
        code = 409,
        message = "같은 요청을 처리하고 있습니다. 잠시 후 다시 시도해 주세요."
    )
}
