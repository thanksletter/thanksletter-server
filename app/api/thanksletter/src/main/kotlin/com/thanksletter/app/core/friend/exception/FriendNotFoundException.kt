package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND

internal class FriendNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : FriendTypeException(
    codeAndMessage = FRIEND_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
