package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendCommandRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendCommandService(
    private val friendQueryRepository: FriendQueryRepository,
    private val friendCommandRepository: FriendCommandRepository,
    private val userQueryService: UserQueryUseCase
) : FriendCommandUseCase {

    @Transactional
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

    @Transactional
    override fun deleteFriendMemosBySource(source: Long) {
        friendCommandRepository.deleteMemosBySource(source = source)
    }

    @Transactional
    override fun deleteFriendMemosByTarget(target: Long) {
        friendCommandRepository.deleteMemosByTarget(target = target)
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
