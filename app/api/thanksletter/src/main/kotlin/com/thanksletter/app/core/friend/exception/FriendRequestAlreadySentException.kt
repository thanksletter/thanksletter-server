package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT

internal class FriendRequestAlreadySentException(
    detailMessage: String?,
    cause: Throwable?
) : FriendTypeException(
    codeAndMessage = FRIEND_REQUEST_ALREADY_SENT,
    detailMessage = detailMessage,
    cause = cause
)
