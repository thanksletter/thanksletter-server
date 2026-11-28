package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.dto.FriendSummariesDto
import com.thanksletter.app.core.friend.persistence.FriendSummaryQueryRepository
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
        cursor: Long?,
        size: Int
    ): FriendSummariesDto {
        val friends = friendSummaryQueryRepository.findActiveBySourceAndCursor(
            source = tlUser.userSeq,
            cursor = cursor,
            size = size + 1
        )
        val friendSummaries = FriendSummariesDto.of(
            friends = friends,
            size = size
        )
        return friendSummaries
    }
}
