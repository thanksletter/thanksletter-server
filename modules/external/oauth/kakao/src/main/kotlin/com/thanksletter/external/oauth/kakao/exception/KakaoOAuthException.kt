package com.thanksletter.external.oauth.kakao.exception

class KakaoOAuthException(
    override val message: String,
    val statusCode: Int?,
    cause: Throwable?
) : RuntimeException(
    message,
    cause
) {

    companion object {
        private const val REJECTED_STATUS_CODE = 400
    }

    fun isRejected(): Boolean {
        return statusCode == REJECTED_STATUS_CODE
    }
}
