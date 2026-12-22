package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.FRIEND
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_HANDLED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_RE_REQUEST_WAITING
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.command.NotificationCreateCommand
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.domain.notification.NotificationType.FRIEND_REQUEST_RECEIVED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendCommandRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestCommandRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestQueryRepository
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendRequestCommandService(
    private val friendQueryRepository: FriendQueryRepository,
    private val friendCommandRepository: FriendCommandRepository,
    private val friendRequestQueryRepository: FriendRequestQueryRepository,
    private val friendRequestCommandRepository: FriendRequestCommandRepository,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val userQueryService: UserQueryUseCase,
    private val notificationCommandService: NotificationCommandUseCase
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
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = requesterUserSeq,
            blockedUserSeq = receiverUserSeq
        )
        if (blocked) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "차단한 사람에게는 친구 요청을 보낼 수 없습니다."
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
                source = requesterUserSeq,
                target = receiverUserSeq
            )
            notifyFriendAdded(
                actorUserSeq = requesterUserSeq,
                userSeq = receiverUserSeq
            )
            return FRIEND
        }
        val sentRequest = friendRequestQueryRepository.findByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = requesterUserSeq,
            receiverUserSeq = receiverUserSeq
        )
        if (sentRequest != null && sentRequest.isAccepted()) {
            sentRequest.resend()
            notifyFriendRequestReceived(
                requesterUserSeq = requesterUserSeq,
                receiverUserSeq = receiverUserSeq
            )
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
        notifyFriendRequestReceived(
            requesterUserSeq = requesterUserSeq,
            receiverUserSeq = receiverUserSeq
        )
        return REQUESTED
    }

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #inviterUserSeq)"]
    )
    override fun createFriendByInvitation(
        tlUser: ThanksLetterUser,
        inviterUserSeq: Long,
        requestedAt: Instant
    ): FriendRequestResult {
        if (tlUser.userSeq == inviterUserSeq) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "내 초대 링크로는 친구를 맺을 수 없습니다."
            )
        }
        if (userQueryService.findInvitationAutoFriendByUserSeq(userSeq = inviterUserSeq) != true) {
            return createFriendRequest(
                tlUser = tlUser,
                command = FriendRequestCreateCommand(
                    receiverUserSeq = inviterUserSeq,
                    requestedAt = requestedAt
                )
            )
        }
        rejectBlockedTarget(
            tlUser = tlUser,
            targetUserSeq = inviterUserSeq
        )
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = tlUser.userSeq,
            target = inviterUserSeq
        )
        if (friend != null && !friend.deleted) {
            throw FriendTypeException.from(codeAndMessage = ALREADY_FRIEND)
        }
        saveFriendsAndAcceptPendingRequests(
            source = tlUser.userSeq,
            target = inviterUserSeq
        )
        notifyFriendAdded(
            actorUserSeq = tlUser.userSeq,
            userSeq = inviterUserSeq
        )
        return FRIEND
    }

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #ownerUserSeq)"],
        waitTime = 3
    )
    override fun createFriendByShareLink(
        tlUser: ThanksLetterUser,
        ownerUserSeq: Long
    ): Boolean {
        if (tlUser.userSeq == ownerUserSeq) {
            return false
        }
        if (!userQueryService.existsActiveUserByUserSeq(userSeq = ownerUserSeq)) {
            return false
        }
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = tlUser.userSeq,
            blockedUserSeq = ownerUserSeq
        )
        val blockedByOwner = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = ownerUserSeq,
            blockedUserSeq = tlUser.userSeq
        )
        if (blocked || blockedByOwner) {
            return false
        }
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = tlUser.userSeq,
            target = ownerUserSeq
        )
        val reverseFriend = friendQueryRepository.findBySourceAndTarget(
            source = ownerUserSeq,
            target = tlUser.userSeq
        )
        if (friend != null || reverseFriend != null) {
            return false
        }
        saveFriendsAndAcceptPendingRequests(
            source = tlUser.userSeq,
            target = ownerUserSeq
        )
        notifyFriendAdded(
            actorUserSeq = tlUser.userSeq,
            userSeq = ownerUserSeq
        )
        return true
    }

    @Transactional
    override fun createFriendDirectly(
        tlUser: ThanksLetterUser,
        targetUserSeq: Long
    ) {
        val blockedByTarget = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = targetUserSeq,
            blockedUserSeq = tlUser.userSeq
        )
        if (blockedByTarget || !userQueryService.existsActiveUserByUserSeq(userSeq = targetUserSeq)) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_INVITATION_NOT_FOUND)
        }
        rejectBlockedTarget(
            tlUser = tlUser,
            targetUserSeq = targetUserSeq
        )
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = tlUser.userSeq,
            target = targetUserSeq
        )
        if (friend != null && !friend.deleted) {
            return
        }
        saveFriendsAndAcceptPendingRequests(
            source = tlUser.userSeq,
            target = targetUserSeq
        )
        notifyFriendAdded(
            actorUserSeq = tlUser.userSeq,
            userSeq = targetUserSeq
        )
    }

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #requesterUserSeq)"]
    )
    override fun acceptFriendRequest(
        tlUser: ThanksLetterUser,
        requesterUserSeq: Long,
        friendRequestSeq: Long
    ) {
        val friendRequest = findPendingReceivedRequest(
            tlUser = tlUser,
            friendRequestSeq = friendRequestSeq
        )
        if (!userQueryService.existsActiveUserByUserSeq(userSeq = friendRequest.requesterUserSeq)) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_USER_NOT_FOUND)
        }
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = friendRequest.receiverUserSeq,
            blockedUserSeq = friendRequest.requesterUserSeq
        )
        if (blocked) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "차단한 사람의 친구 요청은 수락할 수 없습니다."
            )
        }
        friendRequest.accept()
        saveFriends(
            source = friendRequest.receiverUserSeq,
            target = friendRequest.requesterUserSeq
        )
        notifyFriendAdded(
            actorUserSeq = friendRequest.receiverUserSeq,
            userSeq = friendRequest.requesterUserSeq
        )
    }

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["T(com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator).generate(#tlUser.userSeq, #requesterUserSeq)"]
    )
    override fun declineFriendRequest(
        tlUser: ThanksLetterUser,
        requesterUserSeq: Long,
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
        friendRequestCommandRepository.refreshWithLock(friendRequest = friendRequest)
        if (!friendRequest.isPending()) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_REQUEST_ALREADY_HANDLED)
        }
        return friendRequest
    }

    private fun notifyFriendRequestReceived(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ) {
        notificationCommandService.createNotification(
            command = NotificationCreateCommand(
                userSeq = receiverUserSeq,
                type = FRIEND_REQUEST_RECEIVED,
                actorUserSeq = requesterUserSeq
            )
        )
    }

    private fun notifyFriendAdded(
        actorUserSeq: Long,
        userSeq: Long
    ) {
        notificationCommandService.createNotification(
            command = NotificationCreateCommand(
                userSeq = userSeq,
                type = FRIEND_ADDED,
                actorUserSeq = actorUserSeq
            )
        )
    }

    private fun rejectBlockedTarget(
        tlUser: ThanksLetterUser,
        targetUserSeq: Long
    ) {
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = tlUser.userSeq,
            blockedUserSeq = targetUserSeq
        )
        if (blocked) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "차단한 사람과는 친구를 맺을 수 없습니다."
            )
        }
    }

    private fun saveFriendsAndAcceptPendingRequests(
        source: Long,
        target: Long
    ) {
        saveFriends(
            source = source,
            target = target
        )
        acceptPendingRequest(
            requesterUserSeq = source,
            receiverUserSeq = target
        )
        acceptPendingRequest(
            requesterUserSeq = target,
            receiverUserSeq = source
        )
    }

    private fun acceptPendingRequest(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ) {
        val friendRequest = friendRequestQueryRepository.findByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = requesterUserSeq,
            receiverUserSeq = receiverUserSeq
        )
        if (friendRequest != null && friendRequest.isPending()) {
            friendRequest.accept()
        }
    }

    private fun saveFriends(
        source: Long,
        target: Long
    ) {
        saveFriend(
            source = source,
            target = target
        )
        saveFriend(
            source = target,
            target = source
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
