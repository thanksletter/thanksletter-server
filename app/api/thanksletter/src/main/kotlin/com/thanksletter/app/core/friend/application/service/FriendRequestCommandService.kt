package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.FRIEND
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_HANDLED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_RE_REQUEST_WAITING
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendCommandRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestCommandRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendRequestCommandService(
    private val friendQueryRepository: FriendQueryRepository,
    private val friendCommandRepository: FriendCommandRepository,
    private val friendRequestQueryRepository: FriendRequestQueryRepository,
    private val friendRequestCommandRepository: FriendRequestCommandRepository,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val userQueryService: UserQueryUseCase
) : FriendRequestCommandUseCase {

    @Transactional
    override fun createFriendRequest(
        tlUser: ThanksLetterUser,
        command: FriendRequestCreateCommand
    ): FriendRequestResult {
        val requesterUserSeq = tlUser.userSeq
        val receiverUserSeq = command.receiverUserSeq
        if (requesterUserSeq == receiverUserSeq) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "자기 자신에게 친구 요청을 보낼 수 없습니다."
            )
        }
        if (!userQueryService.existsActiveUserByUserSeq(userSeq = receiverUserSeq)) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_USER_NOT_FOUND)
        }
        val blocked = userQueryService.existsBlockByUserSeqAndOtherUserSeq(
            userSeq = requesterUserSeq,
            otherUserSeq = receiverUserSeq
        )
        if (blocked) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "친구 요청을 보낼 수 없는 사용자입니다."
            )
        }
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = requesterUserSeq,
            target = receiverUserSeq
        )
        if (friend != null && !friend.deleted) {
            throw FriendTypeException.from(codeAndMessage = ALREADY_FRIEND)
        }
        if (friend != null && !friend.isReRequestableAt(requestedAt = command.requestedAt)) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_RE_REQUEST_WAITING)
        }
        val receivedRequest = friendRequestQueryRepository.findByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = receiverUserSeq,
            receiverUserSeq = requesterUserSeq
        )
        if (receivedRequest != null && receivedRequest.isPending()) {
            receivedRequest.accept()
            saveFriends(
                userSeq = requesterUserSeq,
                otherUserSeq = receiverUserSeq
            )
            return FRIEND
        }
        val sentRequest = friendRequestQueryRepository.findByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = requesterUserSeq,
            receiverUserSeq = receiverUserSeq
        )
        if (sentRequest != null && sentRequest.isAccepted()) {
            sentRequest.resend()
            return REQUESTED
        }
        if (sentRequest != null) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_ALREADY_SENT)
        }
        friendRequestCommandRepository.save(
            friendRequest = FriendRequestJpaEntity(
                requesterUserSeq = requesterUserSeq,
                receiverUserSeq = receiverUserSeq
            )
        )
        return REQUESTED
    }

    @Transactional
    override fun acceptFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    ) {
        val friendRequest = findPendingReceivedRequest(
            tlUser = tlUser,
            friendRequestSeq = friendRequestSeq
        )
        if (!userQueryService.existsActiveUserByUserSeq(userSeq = friendRequest.requesterUserSeq)) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_USER_NOT_FOUND)
        }
        val blocked = userQueryService.existsBlockByUserSeqAndOtherUserSeq(
            userSeq = friendRequest.receiverUserSeq,
            otherUserSeq = friendRequest.requesterUserSeq
        )
        if (blocked) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "차단한 사용자의 친구 요청은 수락할 수 없습니다."
            )
        }
        friendRequest.accept()
        saveFriends(
            userSeq = friendRequest.receiverUserSeq,
            otherUserSeq = friendRequest.requesterUserSeq
        )
    }

    @Transactional
    override fun declinePendingFriendRequestsByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long
    ) {
        val friendRequests = listOfNotNull(
            friendRequestQueryRepository.findByRequesterUserSeqAndReceiverUserSeq(
                requesterUserSeq = userSeq,
                receiverUserSeq = otherUserSeq
            ),
            friendRequestQueryRepository.findByRequesterUserSeqAndReceiverUserSeq(
                requesterUserSeq = otherUserSeq,
                receiverUserSeq = userSeq
            )
        )
        friendRequests.filter { it.isPending() }
            .forEach { it.decline() }
    }

    @Transactional
    override fun declineFriendRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    ) {
        val friendRequest = findPendingReceivedRequest(
            tlUser = tlUser,
            friendRequestSeq = friendRequestSeq
        )
        friendRequest.decline()
    }

    private fun findPendingReceivedRequest(
        tlUser: ThanksLetterUser,
        friendRequestSeq: Long
    ): FriendRequestJpaEntity {
        val friendRequest = friendRequestQueryService.findFriendRequestEntityByFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        if (!friendRequest.isReceivedBy(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "친구 요청을 처리할 권한이 없습니다."
            )
        }
        if (!friendRequest.isPending()) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_ALREADY_HANDLED)
        }
        return friendRequest
    }

    private fun saveFriends(
        userSeq: Long,
        otherUserSeq: Long
    ) {
        saveFriend(
            source = userSeq,
            target = otherUserSeq
        )
        saveFriend(
            source = otherUserSeq,
            target = userSeq
        )
    }

    private fun saveFriend(
        source: Long,
        target: Long
    ) {
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = source,
            target = target
        )
        if (friend == null) {
            friendCommandRepository.save(
                friend = FriendJpaEntity(
                    source = source,
                    target = target
                )
            )
            return
        }
        friend.restore()
    }
}
