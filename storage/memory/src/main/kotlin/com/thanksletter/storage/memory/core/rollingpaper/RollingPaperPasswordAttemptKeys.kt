package com.thanksletter.storage.memory.core.rollingpaper

internal object RollingPaperPasswordAttemptKeys {

    private const val PASSWORD_ATTEMPT_KEY_PREFIX = "rolling-paper-password-attempt"

    fun createPasswordAttemptKey(
        rollingPaperSeq: Long,
        clientIp: String
    ): String {
        return "$PASSWORD_ATTEMPT_KEY_PREFIX:$rollingPaperSeq:$clientIp"
    }
}
