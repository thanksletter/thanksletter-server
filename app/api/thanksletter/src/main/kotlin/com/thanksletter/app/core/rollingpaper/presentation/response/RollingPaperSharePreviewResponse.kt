package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperSharePreviewDto

class RollingPaperSharePreviewResponse(
    val rollingPaperId: String,
    val title: String,
    val ownerUserSeq: Long,
    val ownerNickname: String,
    val memberCount: Long,
    val member: Boolean,
    val passwordRequired: Boolean
) {

    companion object {
        fun from(preview: RollingPaperSharePreviewDto): RollingPaperSharePreviewResponse {
            return RollingPaperSharePreviewResponse(
                rollingPaperId = preview.rollingPaperId,
                title = preview.title,
                ownerUserSeq = preview.ownerUserSeq,
                ownerNickname = preview.ownerNickname,
                memberCount = preview.memberCount,
                member = preview.member,
                passwordRequired = preview.passwordRequired
            )
        }
    }
}
