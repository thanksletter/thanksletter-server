package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserBlockJpaEntity

interface UserBlockQueryRepository {
    fun findByBlockerUserSeqAndBlockedUserSeq(
        blockerUserSeq: Long,
        blockedUserSeq: Long
    ): UserBlockJpaEntity?

    fun existsActiveByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long
    ): Boolean
}
