package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity

interface FriendRequestQueryUseCase {
    fun findFriendRequestEntityByFriendRequestSeq(friendRequestSeq: Long): FriendRequestJpaEntity

    fun findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ): FriendRequestJpaEntity?

    fun findReceivedFriendRequestSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<FriendRequestSummaryDto>

    fun findSentFriendRequestSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<FriendRequestSummaryDto>
}
