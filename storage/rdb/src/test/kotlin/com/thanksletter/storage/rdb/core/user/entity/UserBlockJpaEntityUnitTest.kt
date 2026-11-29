package com.thanksletter.storage.rdb.core.user.entity

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class UserBlockJpaEntityUnitTest : DescribeSpec(body = {
    fun createUserBlock(): UserBlockJpaEntity {
        return UserBlockJpaEntity(
            blockerUserSeq = 1L,
            blockedUserSeq = 2L
        )
    }

    describe(name = "사용자 차단 해제") {
        context(name = "차단을 해제하면") {
            it(name = "삭제 상태로 변경한다.") {
                val userBlock = createUserBlock()

                userBlock.delete()

                userBlock.deleted shouldBe true
            }
        }
    }

    describe(name = "사용자 다시 차단") {
        context(name = "차단을 해제한 사용자를 다시 차단하면") {
            it(name = "삭제 상태를 해제한다.") {
                val userBlock = createUserBlock()
                userBlock.delete()

                userBlock.restore()

                userBlock.deleted shouldBe false
            }
        }
    }
})
