package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.application.dto.query.FriendInvitationInviterDto
import com.thanksletter.app.core.friend.application.dto.query.FriendInvitationPreviewDto
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.repository.FriendInvitationQueryRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendInvitationQueryService(
    private val friendInvitationQueryRepository: FriendInvitationQueryRepository,
    private val friendQueryRepository: FriendQueryRepository,
    private val userQueryService: UserQueryUseCase
) : FriendInvitationQueryUseCase {

    @Transactional(readOnly = true)
    override fun findInviterUserSeqByToken(
        tlUser: ThanksLetterUser,
        token: String
    ): Long {
        val friendInvitation = friendInvitationQueryRepository.findActiveByToken(token = token)
            ?: throw FriendTypeException.from(codeAndMessage = FRIEND_INVITATION_NOT_FOUND)
        val inviterUserSeq = friendInvitation.inviterUserSeq
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = inviterUserSeq,
            blockedUserSeq = tlUser.userSeq
        )
        if (blocked || !userQueryService.existsActiveUserByUserSeq(userSeq = inviterUserSeq)) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_INVITATION_NOT_FOUND)
        }
        return inviterUserSeq
    }

    @Transactional(readOnly = true)
    override fun findFriendInvitationInviter(
        tlUser: ThanksLetterUser,
        token: String
    ): FriendInvitationInviterDto {
        val inviterUserSeq = findInviterUserSeqByToken(
            tlUser = tlUser,
            token = token
        )
        val nickname = userQueryService.findNicknameByUserSeq(userSeq = inviterUserSeq)
            ?: throw FriendTypeException.from(codeAndMessage = FRIEND_INVITATION_NOT_FOUND)
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = tlUser.userSeq,
            target = inviterUserSeq
        )
        return FriendInvitationInviterDto(
            inviterUserSeq = inviterUserSeq,
            nickname = nickname,
            own = inviterUserSeq == tlUser.userSeq,
            friend = friend != null && !friend.deleted
        )
    }

    @Transactional(readOnly = true)
    override fun findFriendInvitationPreview(token: String): FriendInvitationPreviewDto {
        val friendInvitation = friendInvitationQueryRepository.findActiveByToken(token = token)
            ?: throw FriendTypeException.from(codeAndMessage = FRIEND_INVITATION_NOT_FOUND)
        val inviter = userQueryService.findUserPreviewByUserSeq(userSeq = friendInvitation.inviterUserSeq)
        return FriendInvitationPreviewDto(
            inviterNickname = inviter.nickname,
            inviterProfileImageUrl = inviter.profileImageUrl
        )
    }
}
