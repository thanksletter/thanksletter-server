package com.thanksletter.storage.rdb.core.friend.entity

import com.thanksletter.domain.friend.FriendRequestStatus.ACCEPTED
import com.thanksletter.domain.friend.FriendRequestStatus.DECLINED
import com.thanksletter.domain.friend.FriendRequestStatus.PENDING
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class FriendRequestJpaEntityUnitTest : DescribeSpec(body = {
    val requesterUserSeq = 1L
    val receiverUserSeq = 2L

    fun createFriendRequest(): FriendRequestJpaEntity {
        return FriendRequestJpaEntity(
            requesterUserSeq = requesterUserSeq,
            receiverUserSeq = receiverUserSeq
        )
    }

    describe(name = "친구 요청 수신자 확인") {
        context(name = "요청을 받은 사용자면") {
            it(name = "수신자로 판단한다.") {
                val friendRequest = createFriendRequest()

                val received = friendRequest.isReceivedBy(userSeq = receiverUserSeq)

                received shouldBe true
            }
        }

        context(name = "요청을 보낸 사용자면") {
            it(name = "수신자로 판단하지 않는다.") {
                val friendRequest = createFriendRequest()

                val received = friendRequest.isReceivedBy(userSeq = requesterUserSeq)

                received shouldBe false
            }
        }
    }

    describe(name = "친구 요청 상태 변경") {
        context(name = "새로 생성한 요청이면") {
            it(name = "대기 상태다.") {
                val friendRequest = createFriendRequest()

                friendRequest.status shouldBe PENDING
            }
        }

        context(name = "요청을 수락하면") {
            it(name = "수락 상태로 변경한다.") {
                val friendRequest = createFriendRequest()

                friendRequest.accept()

                friendRequest.status shouldBe ACCEPTED
            }
        }

        context(name = "요청을 거절하면") {
            it(name = "거절 상태로 변경한다.") {
                val friendRequest = createFriendRequest()

                friendRequest.decline()

                friendRequest.status shouldBe DECLINED
            }
        }

        context(name = "수락한 요청을 다시 보내면") {
            it(name = "대기 상태로 변경한다.") {
                val friendRequest = createFriendRequest()
                friendRequest.accept()

                friendRequest.resend()

                friendRequest.status shouldBe PENDING
            }
        }
    }
})
