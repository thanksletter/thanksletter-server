package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.friend.entity.FriendInvitationJpaEntity
import com.thanksletter.storage.rdb.core.friend.entity.FriendInvitationJpaEntity.Companion.TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.friend.repository.FriendInvitationCommandRepository
import com.thanksletter.storage.rdb.core.friend.repository.FriendInvitationQueryRepository
import java.security.SecureRandom
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendInvitationCommandService(
    private val friendInvitationQueryRepository: FriendInvitationQueryRepository,
    private val friendInvitationCommandRepository: FriendInvitationCommandRepository
) : FriendInvitationCommandUseCase {

    companion object {
        private val SECURE_RANDOM = SecureRandom()
    }

    @Transactional
    @DistributedLock(
        name = "friend-invitation",
        keys = ["userSeq"]
    )
    override fun issueFriendInvitation(tlUser: ThanksLetterUser): String {
        val friendInvitation = friendInvitationQueryRepository.findActiveByInviterUserSeq(inviterUserSeq = tlUser.userSeq)
        if (friendInvitation != null) {
            return friendInvitation.token
        }
        val issuedFriendInvitation = FriendInvitationJpaEntity(
            inviterUserSeq = tlUser.userSeq,
            token = generateToken()
        )
        val newFriendInvitation = friendInvitationCommandRepository.save(friendInvitation = issuedFriendInvitation)
        return newFriendInvitation.token
    }

    private fun generateToken(): String {
        return RandomStringUtils.random(TOKEN_LENGTH, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
