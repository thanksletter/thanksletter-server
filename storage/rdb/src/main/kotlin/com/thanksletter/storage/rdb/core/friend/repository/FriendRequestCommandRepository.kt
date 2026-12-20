package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity

interface FriendRequestCommandRepository {
    fun save(friendRequest: FriendRequestJpaEntity): FriendRequestJpaEntity

    fun refreshWithLock(friendRequest: FriendRequestJpaEntity)
}
