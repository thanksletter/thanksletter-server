package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity

interface FriendQueryRepository {
    fun findBySourceAndTarget(
        source: Long,
        target: Long
    ): FriendJpaEntity?
}
