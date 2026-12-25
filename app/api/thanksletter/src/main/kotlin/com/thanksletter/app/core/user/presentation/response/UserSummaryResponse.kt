package com.thanksletter.app.core.user.presentation.response

import com.thanksletter.app.core.user.application.dto.query.UserSummaryDto

class UserSummaryResponse(
    val userSeq: Long,
    val nickname: String
) {

    companion object {
        fun from(user: UserSummaryDto): UserSummaryResponse {
            return UserSummaryResponse(
                userSeq = user.userSeq,
                nickname = user.nickname
            )
        }
    }
}
