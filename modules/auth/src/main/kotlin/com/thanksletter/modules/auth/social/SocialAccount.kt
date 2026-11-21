package com.thanksletter.modules.auth.social

data class SocialAccount(
    val provider: SocialProvider,
    val subject: String
) {

    fun providerCode(): String {
        return provider.code
    }
}
