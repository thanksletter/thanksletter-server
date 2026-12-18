package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_HANDLED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_RE_REQUEST_WAITING
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.modules.api.exception.BusinessException

sealed class FriendTypeException(
    codeAndMessage: FriendCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: FriendCodeAndMessage): FriendTypeException {
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: FriendCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): FriendTypeException {
            return when (codeAndMessage) {
                FRIEND_USER_NOT_FOUND -> FriendUserNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FRIEND_INVITATION_NOT_FOUND -> FriendInvitationNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FRIEND_REQUEST_NOT_FOUND -> FriendRequestNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FRIEND_NOT_FOUND -> FriendNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                ALREADY_FRIEND -> AlreadyFriendException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FRIEND_REQUEST_ALREADY_SENT -> FriendRequestAlreadySentException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FRIEND_REQUEST_ALREADY_HANDLED -> FriendRequestAlreadyHandledException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                FRIEND_RE_REQUEST_WAITING -> FriendReRequestWaitingException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
