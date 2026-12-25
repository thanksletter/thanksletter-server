package com.thanksletter.app.core.friend.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.persistence.FriendSummaryQueryRepository
import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class FriendQueryService(
    private val friendSummaryQueryRepository: FriendSummaryQueryRepository,
    private val friendQueryRepository: FriendQueryRepository,
    private val userQueryService: UserQueryUseCase
) : FriendQueryUseCase {

    @Transactional(readOnly = true)
    override fun findFriendSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<FriendSummaryDto> {
        return friendSummaryQueryRepository.findActiveExceptBlockedBySourceAndCursor(
            source = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun findFriendSummariesByUserSeqAndCursor(
        tlUser: ThanksLetterUser,
        userSeq: Long,
        cursor: Cursor
    ): List<FriendSummaryDto> {
        val friendListPublic = userQueryService.findFriendListPublicByUserSeq(userSeq = userSeq)
            ?: throw FriendTypeException.from(codeAndMessage = FRIEND_USER_NOT_FOUND)
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = tlUser.userSeq,
            blockedUserSeq = userSeq
        )
        if (blocked) {
            throw FriendTypeException.from(codeAndMessage = FRIEND_USER_NOT_FOUND)
        }
        if (!friendListPublic && tlUser.userSeq != userSeq) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "친구 목록을 공개하지 않은 사용자입니다."
            )
        }
        val friendSummaries = friendSummaryQueryRepository.findActiveBySourceAndCursor(
            source = userSeq,
            index = cursor.index,
            size = cursor.limit
        )
        if (tlUser.userSeq == userSeq) {
            return friendSummaries
        }
        return friendSummaries.map {
            it.copy(
                statusMessage = null,
                memo = null
            )
        }
    }

    @Transactional(readOnly = true)
    override fun findFriendBySourceAndTarget(
        source: Long,
        target: Long
    ): FriendJpaEntity? {
        return friendQueryRepository.findBySourceAndTarget(
            source = source,
            target = target
        )
    }

    @Transactional(readOnly = true)
    override fun existsActiveFriendBySourceAndTarget(
        source: Long,
        target: Long
    ): Boolean {
        val friend = friendQueryRepository.findBySourceAndTarget(
            source = source,
            target = target
        )
        if (friend == null || friend.deleted) {
            return false
        }
        return userQueryService.existsActiveUserByUserSeq(userSeq = target)
    }
}
