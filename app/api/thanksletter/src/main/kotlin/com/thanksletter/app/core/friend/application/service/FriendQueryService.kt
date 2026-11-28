package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.persistence.FriendSummaryQueryRepository
import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendQueryService(
    private val friendSummaryQueryRepository: FriendSummaryQueryRepository
) : FriendQueryUseCase {

    @Transactional(readOnly = true)
    override fun findFriendSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<FriendSummaryDto> {
        val friendSummaries = friendSummaryQueryRepository.findActiveBySourceAndCursor(
            source = tlUser.userSeq,
            index = cursor.index,
            size = cursor.fetchLimit()
        )
        return friendSummaries
    }
}
