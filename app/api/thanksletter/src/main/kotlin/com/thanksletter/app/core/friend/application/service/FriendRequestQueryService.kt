package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendRequestQueryService(
    private val friendRequestQueryRepository: FriendRequestQueryRepository
) : FriendRequestQueryUseCase {

    @Transactional(readOnly = true)
    override fun findFriendRequestEntityByFriendRequestSeq(friendRequestSeq: Long): FriendRequestJpaEntity {
        return friendRequestQueryRepository.findActiveByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
            ?: throw FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_NOT_FOUND)
    }
}
