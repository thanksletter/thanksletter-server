package com.thanksletter.app.core.user.application.dto.command

import com.thanksletter.domain.user.TermsCode
import com.thanksletter.storage.rdb.core.user.entity.UserTermsAgreementJpaEntity

data class UserTermsAgreementCreateCommand(val termsCodes: Set<TermsCode>) {

    fun toEntities(
        userSeq: Long,
        agreedVersionsByCode: Map<String, Set<String>>
    ): List<UserTermsAgreementJpaEntity> {
        return termsCodes.filterNot { termsCode -> termsCode.isAgreedIn(agreedVersions = agreedVersionsByCode[termsCode.name].orEmpty()) }
            .map { termsCode ->
                UserTermsAgreementJpaEntity(
                    userSeq = userSeq,
                    termsCode = termsCode.name,
                    termsVersion = termsCode.version
                )
            }
    }
}
