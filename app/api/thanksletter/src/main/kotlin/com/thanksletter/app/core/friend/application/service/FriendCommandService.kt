package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendCommandService(
    private val friendQueryRepository: FriendQueryRepository
) : FriendCommandUseCase {

    @Transactional
    override fun deleteFriendsByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long,
        deletedAt: Instant
    ) {
        val friends = listOfNotNull(
            friendQueryRepository.findBySourceAndTarget(
                source = userSeq,
                target = otherUserSeq
            ),
            friendQueryRepository.findBySourceAndTarget(
                source = otherUserSeq,
                target = userSeq
            )
        )
        friends.filter { !it.deleted }
            .forEach { it.delete(deletedAt = deletedAt) }
    }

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
}
