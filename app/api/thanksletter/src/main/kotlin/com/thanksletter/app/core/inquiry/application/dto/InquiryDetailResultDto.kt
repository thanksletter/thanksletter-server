package com.thanksletter.app.core.inquiry.application.dto

data class InquiryDetailResultDto(
    val inquiry: InquiryDetailDto,
    val photos: List<InquiryPhotoDto>
)
