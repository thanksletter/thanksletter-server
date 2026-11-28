package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_NOT_FOUND

internal class FriendRequestNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : FriendTypeException(
    codeAndMessage = FRIEND_REQUEST_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
