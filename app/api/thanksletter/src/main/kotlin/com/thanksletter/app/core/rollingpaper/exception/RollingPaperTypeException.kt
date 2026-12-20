package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ALREADY_ROLLING_PAPER_MEMBER
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.FRIEND_ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_ALREADY_REPORTED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_HANDLED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_SENT
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_JOIN_LOCKED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_MISMATCH
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.modules.api.exception.BusinessException

sealed class RollingPaperTypeException(
    codeAndMessage: RollingPaperCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: RollingPaperCodeAndMessage): RollingPaperTypeException {
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: RollingPaperCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): RollingPaperTypeException {
            return when (codeAndMessage) {
                POST_IT_NOT_FOUND -> PostItNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_NOT_FOUND -> RollingPaperNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_MEMBER_NOT_FOUND -> RollingPaperMemberNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FRIEND_ROLLING_PAPER_NOT_FOUND -> FriendRollingPaperNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                POST_IT_RESTORE_EXPIRED -> PostItRestoreExpiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                PERSONAL_ROLLING_PAPER_UNDELETABLE -> PersonalRollingPaperUndeletableException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                PERSONAL_ROLLING_PAPER_ALREADY_EXISTS -> PersonalRollingPaperAlreadyExistsException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_RESTORE_EXPIRED -> RollingPaperRestoreExpiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                POST_IT_ALREADY_REPORTED -> PostItAlreadyReportedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ALREADY_ROLLING_PAPER_MEMBER -> AlreadyRollingPaperMemberException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_INVITATION_ALREADY_SENT -> RollingPaperInvitationAlreadySentException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_PASSWORD_MISMATCH -> RollingPaperPasswordMismatchException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_INVITATION_NOT_FOUND -> RollingPaperInvitationNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_INVITATION_ALREADY_HANDLED -> RollingPaperInvitationAlreadyHandledException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ROLLING_PAPER_JOIN_LOCKED -> RollingPaperJoinLockedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
