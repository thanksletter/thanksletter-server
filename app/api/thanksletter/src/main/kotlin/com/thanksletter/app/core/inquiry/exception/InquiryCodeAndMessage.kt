package com.thanksletter.app.core.inquiry.exception

import com.thanksletter.domain.inquiry.InquiryRegisterPolicy.REGISTER_LIMIT
import com.thanksletter.domain.inquiry.InquiryRegisterPolicy.REGISTER_LIMIT_PERIOD
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class InquiryCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    INQUIRY_NOT_FOUND(
        code = 404,
        message = "문의를 찾을 수 없습니다."
    ),
    INQUIRY_REGISTER_LIMIT_EXCEEDED(
        code = 429,
        message = "문의는 ${REGISTER_LIMIT_PERIOD.toMinutes()}분에 ${REGISTER_LIMIT}건까지 등록할 수 있습니다. 잠시 후 다시 시도해 주세요."
    )
}
