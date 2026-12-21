package com.thanksletter.app.core.rollingpaper.application.validator

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.rollingpaper.RollingPaper
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.friend.repository.FriendQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import org.springframework.stereotype.Component

@Component
class RollingPaperValidator(
    private val rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository,
    private val rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository,
    private val userQueryUseCase: UserQueryUseCase,
    private val friendQueryRepository: FriendQueryRepository
) {

    fun validateOwner(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        if (rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return
        }
        if (rollingPaper.deleted) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        throw CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = detailMessage
        )
    }

    fun validateOwnerOrMember(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        if (rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return
        }
        val member = rollingPaper.isGroup()
                && rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
                    rollingPaperSeq = rollingPaper.seq!!,
                    userSeq = tlUser.userSeq
                )
        if (!member) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = detailMessage
            )
        }
    }

    fun validateViewer(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        val author = !rollingPaper.isGroup()
                && !rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)
                && !rollingPaper.isClosedTo(userSeq = tlUser.userSeq)
                && rollingPaperPostItQueryRepository.existsActiveByRollingPaperSeqAndAuthorUserSeq(
                    rollingPaperSeq = rollingPaper.seq!!,
                    authorUserSeq = tlUser.userSeq
                )
        if (author && !existsBlockBetween(ownerUserSeq = rollingPaper.userSeq, visitorUserSeq = tlUser.userSeq)) {
            return
        }
        validateOwnerOrMember(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = detailMessage
        )
    }

    fun validateMember(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        val member = rollingPaper.isGroup()
                && rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
                    rollingPaperSeq = rollingPaper.seq!!,
                    userSeq = tlUser.userSeq
                )
        if (!member) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = detailMessage
            )
        }
    }

    fun validateAuthorParticipation(
        rollingPaper: RollingPaper,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        if (!rollingPaper.group || rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return
        }
        val member = rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaper.seq,
            userSeq = tlUser.userSeq
        )
        if (!member) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = detailMessage
            )
        }
    }

    fun validateParticipant(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        if (!rollingPaper.isGroup()) {
            validatePersonalVisitor(
                rollingPaper = rollingPaper,
                tlUser = tlUser
            )
            return
        }
        val member = rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaper.seq!!,
            userSeq = tlUser.userSeq
        )
        if (!member) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = detailMessage
            )
        }
    }

    fun validatePostItWriter(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        if (rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return
        }
        val member = rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaper.seq!!,
            userSeq = tlUser.userSeq
        )
        if (!member) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = detailMessage
            )
        }
        if (!rollingPaper.isGroup()) {
            validatePersonalVisitor(
                rollingPaper = rollingPaper,
                tlUser = tlUser
            )
        }
    }

    private fun validatePersonalVisitor(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser
    ) {
        if (rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return
        }
        val hidden = rollingPaper.isClosedTo(userSeq = tlUser.userSeq)
                || existsBlockBetween(
                    ownerUserSeq = rollingPaper.userSeq,
                    visitorUserSeq = tlUser.userSeq
                )
        if (hidden) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        validateNotDeletedFriend(
            ownerUserSeq = rollingPaper.userSeq,
            visitorUserSeq = tlUser.userSeq
        )
    }

    fun validateNotDeletedFriend(
        ownerUserSeq: Long,
        visitorUserSeq: Long
    ) {
        val deletedFriend = friendQueryRepository.findBySourceAndTarget(
            source = ownerUserSeq,
            target = visitorUserSeq
        )?.deleted == true || friendQueryRepository.findBySourceAndTarget(
            source = visitorUserSeq,
            target = ownerUserSeq
        )?.deleted == true
        if (deletedFriend) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
    }

    private fun existsBlockBetween(
        ownerUserSeq: Long,
        visitorUserSeq: Long
    ): Boolean {
        return userQueryUseCase.existsBlockByBlockerAndBlocked(
            blockerUserSeq = ownerUserSeq,
            blockedUserSeq = visitorUserSeq
        ) || userQueryUseCase.existsBlockByBlockerAndBlocked(
            blockerUserSeq = visitorUserSeq,
            blockedUserSeq = ownerUserSeq
        )
    }
}
