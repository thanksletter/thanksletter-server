package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendCommandService(
    private val friendQueryRepository: FriendQueryRepository,
    private val userQueryService: UserQueryUseCase
) : FriendCommandUseCase {

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "friendUserSeq"],
        sorted = true
    )
    override fun deleteFriend(
        tlUser: ThanksLetterUser,
        command: FriendDeleteCommand
    ) {
        val userSeq = tlUser.userSeq
        val friendUserSeq = command.friendUserSeq
        if (userSeq == friendUserSeq) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "자기 자신은 친구에서 삭제할 수 없습니다."
            )
        }
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = userSeq,
            target = friendUserSeq
        )
        val reverseFriend = friendQueryRepository.findBySourceAndTarget(
            source = friendUserSeq,
            target = userSeq
        )
        if (friend == null || friend.deleted) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_NOT_FOUND)
        }
        friend.delete(deletedAt = command.deletedAt)
        reverseFriend?.delete(deletedAt = command.deletedAt)
    }

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "friendUserSeq"],
        sorted = true
    )
    override fun updateFriendMemo(
        tlUser: ThanksLetterUser,
        command: FriendMemoUpdateCommand
    ) {
        val friend = findActiveFriend(
            source = tlUser.userSeq,
            target = command.friendUserSeq
        )
        friend.updateMemo(memo = command.memo)
    }

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "friendUserSeq"],
        sorted = true
    )
    override fun deleteFriendMemoByFriendUserSeq(
        tlUser: ThanksLetterUser,
        friendUserSeq: Long
    ) {
        val friend = findActiveFriend(
            source = tlUser.userSeq,
            target = friendUserSeq
        )
        friend.deleteMemo()
    }

    private fun findActiveFriend(
        source: Long,
        target: Long
    ): FriendJpaEntity {
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = source,
            target = target
        )
        if (friend == null || friend.deleted || !userQueryService.existsActiveUserByUserSeq(userSeq = target)) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_NOT_FOUND)
        }
        return friend
    }
}
