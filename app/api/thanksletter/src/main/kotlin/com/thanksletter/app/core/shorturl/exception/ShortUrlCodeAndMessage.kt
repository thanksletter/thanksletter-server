package com.thanksletter.app.core.shorturl.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class ShortUrlCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    SHORT_URL_NOT_FOUND(
        code = 404,
        message = "링크를 찾을 수 없습니다."
    ),
    SHORT_URL_REVOKED(
        code = 409,
        message = "더 이상 사용할 수 없는 링크입니다."
    ),
    SHORT_URL_GENERATION_FAILED(
        code = 500,
        message = "짧은 링크를 만들지 못했습니다."
    )
}
