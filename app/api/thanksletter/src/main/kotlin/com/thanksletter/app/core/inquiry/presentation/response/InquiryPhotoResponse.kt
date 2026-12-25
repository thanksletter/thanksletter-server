package com.thanksletter.app.core.inquiry.presentation.response

import com.thanksletter.app.core.inquiry.application.dto.query.InquiryPhotoDto

class InquiryPhotoResponse(
    val fileId: String,
    val url: String
) {

    companion object {
        fun from(photo: InquiryPhotoDto): InquiryPhotoResponse {
            return InquiryPhotoResponse(
                fileId = photo.fileId,
                url = photo.url
            )
        }
    }
}
