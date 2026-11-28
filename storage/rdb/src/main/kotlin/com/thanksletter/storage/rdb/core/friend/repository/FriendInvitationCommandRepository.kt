package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendInvitationJpaEntity

interface FriendInvitationCommandRepository {
    fun save(friendInvitation: FriendInvitationJpaEntity): FriendInvitationJpaEntity
}
