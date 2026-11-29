package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_HANDLED

internal class FriendRequestAlreadyHandledException(
    detailMessage: String?,
    cause: Throwable?
) : FriendTypeException(
    codeAndMessage = FRIEND_REQUEST_ALREADY_HANDLED,
    detailMessage = detailMessage,
    cause = cause
)
