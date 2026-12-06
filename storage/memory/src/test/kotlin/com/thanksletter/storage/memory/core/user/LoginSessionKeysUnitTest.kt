package com.thanksletter.storage.memory.core.user

import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createLoginSessionKey
import com.thanksletter.storage.memory.core.user.LoginSessionKeys.createUserLoginSessionsKey
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.lettuce.core.cluster.SlotHash

class LoginSessionKeysUnitTest : DescribeSpec(body = {
    val userSeq = 3L

    describe(name = "로그인 세션 키의 Redis 클러스터 슬롯") {
        context(name = "같은 사용자의 로그인 세션 키와 사용자별 로그인 세션 목록 키면") {
            it(name = "같은 슬롯에 배정된다.") {
                val loginSessionKey = createLoginSessionKey(
                    userSeq = userSeq,
                    sessionId = "aaaa-1111"
                )
                val userLoginSessionsKey = createUserLoginSessionsKey(userSeq = userSeq)

                val loginSessionSlot = SlotHash.getSlot(loginSessionKey)
                val userLoginSessionsSlot = SlotHash.getSlot(userLoginSessionsKey)

                loginSessionSlot shouldBe userLoginSessionsSlot
            }
        }

        context(name = "같은 사용자가 서로 다른 기기에서 로그인한 세션 키면") {
            it(name = "같은 슬롯에 배정된다.") {
                val firstLoginSessionKey = createLoginSessionKey(
                    userSeq = userSeq,
                    sessionId = "aaaa-1111"
                )
                val secondLoginSessionKey = createLoginSessionKey(
                    userSeq = userSeq,
                    sessionId = "bbbb-2222"
                )

                val firstLoginSessionSlot = SlotHash.getSlot(firstLoginSessionKey)
                val secondLoginSessionSlot = SlotHash.getSlot(secondLoginSessionKey)

                firstLoginSessionSlot shouldBe secondLoginSessionSlot
            }
        }
    }
})
