package com.thanksletter.app.core.inquiry.presentation

import com.thanksletter.app.core.inquiry.facade.InquiryFacade
import com.thanksletter.app.core.inquiry.presentation.request.InquiryPhotoUploadsRequest
import com.thanksletter.app.core.inquiry.presentation.request.InquiryRegisterRequest
import com.thanksletter.app.core.inquiry.presentation.response.InquiryPhotoUploadResponse
import com.thanksletter.app.core.inquiry.presentation.response.InquiryRegisterResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/inquiries"])
class InquiryCommandApi(
    private val inquiryFacade: InquiryFacade,
    private val validator: InquiryClientValidator
) {

    @PostMapping
    fun registerInquiry(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: InquiryRegisterRequest
    ): ApiResponse<InquiryRegisterResponse> {
        val command = validator.validateInquiryRegisterRequest(request = request)
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = InquiryRegisterResponse.from(inquirySeq = inquirySeq)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PostMapping(path = ["/photos/upload-urls"])
    fun issueInquiryPhotoUploads(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: InquiryPhotoUploadsRequest
    ): ApiResponse<List<InquiryPhotoUploadResponse>> {
        val commands = validator.validateInquiryPhotoUploadsRequest(request = request)
        val uploads = inquiryFacade.issueInquiryPhotoUploads(
            tlUser = thanksLetterUser,
            commands = commands,
            issuedAt = Instant.now()
        )
        val payload = uploads.map { InquiryPhotoUploadResponse.from(upload = it) }
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }
}
