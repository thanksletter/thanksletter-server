package com.thanksletter.app.core.friend.application

import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity

interface FriendRequestQueryUseCase {
    fun findFriendRequestEntityByFriendRequestSeq(friendRequestSeq: Long): FriendRequestJpaEntity
}
