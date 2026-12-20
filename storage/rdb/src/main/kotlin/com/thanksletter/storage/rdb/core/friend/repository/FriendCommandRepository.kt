package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity

interface FriendCommandRepository {
    fun save(friend: FriendJpaEntity): FriendJpaEntity

    fun deleteMemosBySource(source: Long)

    fun deleteMemosByTarget(target: Long)
}
