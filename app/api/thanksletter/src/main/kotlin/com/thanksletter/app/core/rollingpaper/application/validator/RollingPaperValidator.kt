package com.thanksletter.app.core.rollingpaper.application.validator

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class RollingPaperValidator(
    private val rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository,
    private val passwordEncoder: PasswordEncoder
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

    fun validateParticipant(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser,
        detailMessage: String
    ) {
        if (!rollingPaper.isGroup()) {
            if (rollingPaper.isClosedTo(userSeq = tlUser.userSeq)) {
                throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
            }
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

    fun validateAnonymousJoinable(rollingPaper: RollingPaperJpaEntity) {
        if (!rollingPaper.isGroup()) {
            if (rollingPaper.isLinkClosed()) {
                throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
            }
            return
        }
        if (!rollingPaper.hasPassword()) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "비밀번호가 없는 함께 쓰기에는 비회원이 참여할 수 없습니다."
            )
        }
    }

    fun matchesPassword(
        rollingPaper: RollingPaperJpaEntity,
        password: String?
    ): Boolean {
        if (password == null || rollingPaper.passwordHash == null) {
            return false
        }
        return passwordEncoder.matches(password, rollingPaper.passwordHash)
    }
}
