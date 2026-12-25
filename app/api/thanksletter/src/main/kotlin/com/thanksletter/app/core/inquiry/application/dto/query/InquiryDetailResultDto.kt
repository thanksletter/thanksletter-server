package com.thanksletter.app.core.inquiry.application.dto.query

import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity

data class InquiryDetailResultDto(
    val inquiry: InquiryJpaEntity,
    val photos: List<InquiryPhotoDto>
)
