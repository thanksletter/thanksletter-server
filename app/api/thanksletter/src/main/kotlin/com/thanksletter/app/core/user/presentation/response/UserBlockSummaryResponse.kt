package com.thanksletter.app.core.user.presentation.response

import com.thanksletter.app.core.user.persistence.dto.UserBlockSummaryDto

class UserBlockSummaryResponse(
    val userSeq: Long,
    val nickname: String?
) {

    companion object {
        fun from(userBlock: UserBlockSummaryDto): UserBlockSummaryResponse {
            return UserBlockSummaryResponse(
                userSeq = userBlock.userSeq,
                nickname = userBlock.nickname
            )
        }
    }
}
