package com.thanksletter.support.log

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class LogMaskerUnitTest : DescribeSpec(body = {
    describe(name = "요청 본문 마스킹") {
        context(name = "비밀번호와 토큰이 존재하면") {
            it(name = "모든 값을 마스킹한다.") {
                val masked = LogMasker.maskJson(json = """{"password":"1234","shareToken":"abc","code":"xyz"}""".toByteArray())

                masked shouldBe """{"password":"***","shareToken":"***","code":"***"}"""
            }
        }

        context(name = "비밀번호 이름의 대소문자가 다르면") {
            it(name = "대소문자를 구분하지 않고 마스킹한다.") {
                val masked = LogMasker.maskJson(json = """{"Password":"1234","SHARETOKEN":"abc"}""".toByteArray())

                masked shouldBe """{"Password":"***","SHARETOKEN":"***"}"""
            }
        }

        context(name = "사용자가 작성한 내용이 존재하면") {
            it(name = "글자 수만 기록한다.") {
                val masked = LogMasker.maskJson(json = """{"content":"고마워요","memo":"친구"}""".toByteArray())

                masked shouldBe """{"content":"***(4자)","memo":"***(2자)"}"""
            }
        }

        context(name = "마스킹 대상이 아닌 값이면") {
            it(name = "기존 타입으로 기록한다.") {
                val masked = LogMasker.maskJson(json = """{"title":"생일","positionX":10,"anonymous":true,"reasonCode":"SPAM"}""".toByteArray())

                masked shouldBe """{"title":"생일","positionX":10,"anonymous":true,"reasonCode":"SPAM"}"""
            }
        }

        context(name = "목록에 포함된 객체에 비밀번호가 존재하면") {
            it(name = "객체 내부의 값도 마스킹한다.") {
                val masked = LogMasker.maskJson(json = """{"items":[{"password":"1234"}]}""".toByteArray())

                masked shouldBe """{"items":[{"password":"***"}]}"""
            }
        }

        context(name = "JSON 형식이 올바르지 않으면") {
            it(name = "본문을 기록하지 않는다.") {
                val masked = LogMasker.maskJson(json = """{"password":"1234""".toByteArray())

                masked shouldBe null
            }
        }

        context(name = "비밀번호가 객체이면") {
            it(name = "객체 전체를 마스킹한다.") {
                val masked = LogMasker.maskJson(json = """{"password":{"value":"1234"},"title":"생일"}""".toByteArray())

                masked shouldBe """{"password":"***","title":"생일"}"""
            }
        }

        context(name = "본문에 JSON이 연속으로 존재하면") {
            it(name = "첫 번째 객체만 기록한다.") {
                val masked = LogMasker.maskJson(json = """{"title":"생일"}{"title":"축하"}""".toByteArray())

                masked shouldBe """{"title":"생일"}"""
            }
        }

        context(name = "본문에 올바르지 않은 유니코드 문자가 존재하면") {
            it(name = "이스케이프 형식으로 기록한다.") {
                val json = "{\"title\":\"\\uD800\"}"

                val masked = LogMasker.maskJson(json = json.toByteArray())

                masked shouldBe json
            }
        }

        context(name = "본문이 객체가 아니면") {
            it(name = "본문을 기록하지 않는다.") {
                val masked = LogMasker.maskJson(json = "[1,2]".toByteArray())

                masked shouldBe null
            }
        }
    }
})
