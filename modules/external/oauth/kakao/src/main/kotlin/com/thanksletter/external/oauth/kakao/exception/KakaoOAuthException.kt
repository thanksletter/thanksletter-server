package com.thanksletter.external.oauth.kakao.exception

class KakaoOAuthException(
    override val message: String,
    val statusCode: Int?,
    val errorCode: String?,
    cause: Throwable?
) : RuntimeException(
    message,
    cause
) {

    companion object {
        private const val INVALID_AUTHORIZATION_CODE_ERROR_CODE = "KOE320"
    }

    fun isInvalidAuthorizationCode(): Boolean {
        return errorCode == INVALID_AUTHORIZATION_CODE_ERROR_CODE
    }
}
