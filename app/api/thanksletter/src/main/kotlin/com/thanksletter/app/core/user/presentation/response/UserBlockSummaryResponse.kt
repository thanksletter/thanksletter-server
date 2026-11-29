package com.thanksletter.app.core.user.presentation.response

import com.thanksletter.app.core.user.persistence.dto.UserBlockSummaryDto

class UserBlockSummaryResponse(
    val userBlockSeq: Long,
    val userSeq: Long,
    val nickname: String
) {

    companion object {
        fun from(userBlock: UserBlockSummaryDto): UserBlockSummaryResponse {
            return UserBlockSummaryResponse(
                userBlockSeq = userBlock.userBlockSeq,
                userSeq = userBlock.userSeq,
                nickname = userBlock.nickname
            )
        }
    }
}
