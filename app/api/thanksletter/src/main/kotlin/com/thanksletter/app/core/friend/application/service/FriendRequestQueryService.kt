package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.persistence.FriendRequestSummaryQueryRepository
import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendRequestQueryService(
    private val friendRequestQueryRepository: FriendRequestQueryRepository,
    private val friendRequestSummaryQueryRepository: FriendRequestSummaryQueryRepository
) : FriendRequestQueryUseCase {

    @Transactional(readOnly = true)
    override fun findFriendRequestEntityByFriendRequestSeq(friendRequestSeq: Long): FriendRequestJpaEntity {
        return friendRequestQueryRepository.findActiveByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
            ?: throw FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findReceivedFriendRequestSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<FriendRequestSummaryDto> {
        val friendRequestSummaries = friendRequestSummaryQueryRepository.findPendingByReceiverUserSeqAndCursor(
            receiverUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
        return friendRequestSummaries
    }

    @Transactional(readOnly = true)
    override fun findSentFriendRequestSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<FriendRequestSummaryDto> {
        val friendRequestSummaries = friendRequestSummaryQueryRepository.findPendingByRequesterUserSeqAndCursor(
            requesterUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
        return friendRequestSummaries
    }
}
