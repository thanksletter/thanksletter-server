package com.thanksletter.modules.auth.user

class ThanksLetterUser private constructor(
    val userSeq: Long,
    val sessionId: String
) {

    companion object {
        fun of(
            userSeq: Long,
            sessionId: String
        ): ThanksLetterUser {
            return ThanksLetterUser(
                userSeq = userSeq,
                sessionId = sessionId
            )
        }
    }

    override fun toString(): String {
        return "ThanksLetterUser(userSeq=$userSeq)"
    }
}
