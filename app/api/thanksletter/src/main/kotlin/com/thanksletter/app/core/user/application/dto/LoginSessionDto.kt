package com.thanksletter.app.core.user.application.dto

import com.thanksletter.domain.user.TermsCode
import com.thanksletter.modules.auth.user.ThanksLetterUser

class LoginSessionDto(
    val tlUser: ThanksLetterUser,
    private val agreedTermsVersions: String?
) {

    fun isCurrentTermsAgreed(): Boolean {
        return agreedTermsVersions == TermsCode.findCurrentVersions()
    }
}
