package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND

internal class AlreadyFriendException(
    detailMessage: String?,
    cause: Throwable?
) : FriendTypeException(
    codeAndMessage = ALREADY_FRIEND,
    detailMessage = detailMessage,
    cause = cause
)
