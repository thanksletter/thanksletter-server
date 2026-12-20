package com.thanksletter.app.core.inquiry.presentation

import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.app.core.inquiry.facade.InquiryFacade
import com.thanksletter.app.core.inquiry.presentation.response.InquiryDetailResponse
import com.thanksletter.app.core.inquiry.presentation.response.InquirySummaryResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/inquiries"])
class InquiryQueryApi(
    private val inquiryQueryService: InquiryQueryUseCase,
    private val inquiryFacade: InquiryFacade,
    private val validator: InquiryClientValidator
) {

    @GetMapping
    fun findInquirySummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<InquirySummaryResponse>> {
        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = inquiries.map { InquirySummaryResponse.from(inquiry = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{inquirySeq}"])
    fun findInquiryDetailByInquirySeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "inquirySeq") inquirySeq: Long
    ): ApiResponse<InquiryDetailResponse> {
        validator.validateInquirySeq(inquirySeq = inquirySeq)
        val inquiry = inquiryFacade.findInquiryDetail(
            tlUser = thanksLetterUser,
            inquirySeq = inquirySeq
        )
        val payload = InquiryDetailResponse.from(result = inquiry)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
