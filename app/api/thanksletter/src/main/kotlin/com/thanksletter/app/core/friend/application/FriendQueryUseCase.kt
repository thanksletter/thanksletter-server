package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity

interface FriendQueryUseCase {
    fun findFriendSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<FriendSummaryDto>

    fun findFriendSummariesByUserSeqAndCursor(
        tlUser: ThanksLetterUser,
        userSeq: Long,
        cursor: Cursor
    ): List<FriendSummaryDto>

    fun findFriendBySourceAndTarget(
        source: Long,
        target: Long
    ): FriendJpaEntity?

    fun existsActiveFriendBySourceAndTarget(
        source: Long,
        target: Long
    ): Boolean
}
