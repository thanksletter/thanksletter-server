package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendInvitationJpaEntity

interface FriendInvitationQueryRepository {
    fun findActiveByInviterUserSeq(inviterUserSeq: Long): FriendInvitationJpaEntity?

    fun findActiveByToken(token: String): FriendInvitationJpaEntity?
}
