package com.thanksletter.domain.user

import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class TermsCodeUnitTest : DescribeSpec(body = {
    describe(name = "필수 약관 포함 여부 판단") {
        context(name = "서비스 이용약관과 개인정보 수집·이용 동의가 모두 있으면") {
            it(name = "모두 포함한 것이다.") {
                val included = TermsCode.isAllIncluded(termsCodes = setOf(SERVICE, PRIVACY))

                included shouldBe true
            }
        }

        context(name = "개인정보 수집·이용 동의가 없으면") {
            it(name = "모두 포함하지 않은 것이다.") {
                val included = TermsCode.isAllIncluded(termsCodes = setOf(SERVICE))

                included shouldBe false
            }
        }
    }

    describe(name = "현재 약관 동의 여부 판단") {
        context(name = "서비스 이용약관과 개인정보 수집·이용 동의 모두 현재 버전에 동의했으면") {
            it(name = "모두 동의한 것이다.") {
                val agreed = TermsCode.isAllAgreed(
                    agreedVersionsByCode = mapOf(
                        SERVICE.name to setOf(SERVICE.version),
                        PRIVACY.name to setOf(PRIVACY.version)
                    )
                )

                agreed shouldBe true
            }
        }

        context(name = "개인정보 수집·이용 동의 기록이 없으면") {
            it(name = "모두 동의하지 않은 것이다.") {
                val agreed = TermsCode.isAllAgreed(agreedVersionsByCode = mapOf(SERVICE.name to setOf(SERVICE.version)))

                agreed shouldBe false
            }
        }

        context(name = "개인정보 수집·이용 동의를 현재 버전이 아닌 버전에만 동의했으면") {
            it(name = "모두 동의하지 않은 것이다.") {
                val agreed = TermsCode.isAllAgreed(
                    agreedVersionsByCode = mapOf(
                        SERVICE.name to setOf(SERVICE.version),
                        PRIVACY.name to setOf("0.9")
                    )
                )

                agreed shouldBe false
            }
        }

        context(name = "동의 기록이 하나도 없으면") {
            it(name = "모두 동의하지 않은 것이다.") {
                val agreed = TermsCode.isAllAgreed(agreedVersionsByCode = emptyMap())

                agreed shouldBe false
            }
        }
    }
})
