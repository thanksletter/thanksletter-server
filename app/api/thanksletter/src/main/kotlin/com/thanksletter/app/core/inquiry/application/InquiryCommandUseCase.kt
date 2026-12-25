package com.thanksletter.app.core.inquiry.application

import com.thanksletter.app.core.inquiry.application.dto.command.InquiryRegisterCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface InquiryCommandUseCase {
    fun registerInquiry(
        tlUser: ThanksLetterUser,
        command: InquiryRegisterCommand
    ): Long
}
