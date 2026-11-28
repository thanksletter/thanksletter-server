package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.UserBlockQueryUseCase
import com.thanksletter.app.core.user.persistence.UserBlockSummaryQueryRepository
import com.thanksletter.app.core.user.persistence.dto.UserBlockSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserBlockQueryService(
    private val userBlockSummaryQueryRepository: UserBlockSummaryQueryRepository
) : UserBlockQueryUseCase {

    @Transactional(readOnly = true)
    override fun findUserBlockSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<UserBlockSummaryDto> {
        val userBlockSummaries = userBlockSummaryQueryRepository.findActiveByBlockerUserSeqAndCursor(
            blockerUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.fetchLimit()
        )
        return userBlockSummaries
    }
}
