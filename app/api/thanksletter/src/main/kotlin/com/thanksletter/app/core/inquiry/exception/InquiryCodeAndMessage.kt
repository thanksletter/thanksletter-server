package com.thanksletter.app.core.inquiry.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class InquiryCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    INQUIRY_NOT_FOUND(
        code = 404,
        message = "문의를 찾을 수 없습니다."
    )
}
