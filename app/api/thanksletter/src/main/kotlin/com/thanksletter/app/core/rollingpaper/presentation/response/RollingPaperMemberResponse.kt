package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperMemberDto

class RollingPaperMemberResponse(
    val userSeq: Long,
    val nickname: String,
    val owner: Boolean
) {

    companion object {
        fun from(member: RollingPaperMemberDto): RollingPaperMemberResponse {
            return RollingPaperMemberResponse(
                userSeq = member.userSeq,
                nickname = member.nickname,
                owner = member.owner
            )
        }
    }
}
