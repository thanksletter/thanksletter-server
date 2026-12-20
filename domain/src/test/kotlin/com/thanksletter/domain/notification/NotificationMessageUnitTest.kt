package com.thanksletter.domain.notification

import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.domain.notification.NotificationType.FRIEND_REQUEST_RECEIVED
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.domain.notification.NotificationType.POST_IT_RECEIVED
import com.thanksletter.domain.notification.NotificationType.ROLLING_PAPER_INVITED
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class NotificationMessageUnitTest : DescribeSpec(body = {
    describe(name = "알림 문구 생성") {
        context(name = "알림 종류마다") {
            it(name = "보낸 사람의 닉네임을 넣은 문구를 만든다.") {
                NotificationMessage.create(type = FRIEND_REQUEST_RECEIVED, actorNickname = "지민") shouldBe
                        "지민 님이 친구 요청을 보냈어요."
                NotificationMessage.create(type = FRIEND_ADDED, actorNickname = "지민") shouldBe
                        "지민 님과 친구가 됐어요."
                NotificationMessage.create(type = NOTE_RECEIVED, actorNickname = "지민") shouldBe
                        "지민 님이 쪽지를 보냈어요."
                NotificationMessage.create(
                    type = ROLLING_PAPER_INVITED,
                    actorNickname = "지민",
                    targetTitle = "졸업 축하해"
                ) shouldBe "지민 님이 '졸업 축하해' 롤링 페이퍼에 초대했어요."
                NotificationMessage.create(
                    type = POST_IT_RECEIVED,
                    actorNickname = "지민",
                    targetTitle = "졸업 축하해"
                ) shouldBe "지민 님이 '졸업 축하해' 롤링 페이퍼에 포스트잇을 붙였어요."
            }
        }

        context(name = "닉네임이 없으면") {
            it(name = "알 수 없음으로 표시한다.") {
                NotificationMessage.create(type = NOTE_RECEIVED, actorNickname = null) shouldBe
                        "알 수 없음 님이 쪽지를 보냈어요."
            }
        }

        context(name = "문구가 최대 길이를 넘으면") {
            it(name = "최대 길이에 맞춰 줄임표로 끝낸다.") {
                val message = NotificationMessage.create(
                    type = ROLLING_PAPER_INVITED,
                    actorNickname = "지민",
                    targetTitle = "가".repeat(n = 300)
                )

                message.length shouldBe NotificationMessage.MAX_LENGTH
                message.last() shouldBe '…'
            }
        }
    }
})
