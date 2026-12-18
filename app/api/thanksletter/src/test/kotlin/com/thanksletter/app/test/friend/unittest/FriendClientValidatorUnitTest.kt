package com.thanksletter.app.test.friend.unittest

import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.Instant

class FriendClientValidatorUnitTest : DescribeSpec(body = {
    val validator = FriendClientValidator()

    describe(name = "친구 요청 검증") {
        context(name = "받을 사용자 식별자가 1 이상이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateFriendRequestCreateRequest(
                    request = FriendRequestCreateRequest(receiverUserSeq = 1L),
                    requestedAt = Instant.now()
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "받을 사용자 식별자가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendRequestCreateRequest(
                        request = FriendRequestCreateRequest(receiverUserSeq = null),
                        requestedAt = Instant.now()
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "받을 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendRequestCreateRequest(
                        request = FriendRequestCreateRequest(receiverUserSeq = 0L),
                        requestedAt = Instant.now()
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "친구 요청 식별자 검증") {
        context(name = "1 이상이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendRequestSeq(friendRequestSeq = 1L)
                }
            }
        }

        context(name = "0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendRequestSeq(friendRequestSeq = 0L)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "친구 사용자 식별자 검증") {
        context(name = "1 이상이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendUserSeq(friendUserSeq = 1L)
                }
            }
        }

        context(name = "0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendUserSeq(friendUserSeq = 0L)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "친구 목록 조회 요청 검증") {
        context(name = "사용자 식별자가 없으면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendSummariesRequest(userSeq = null)
                }
            }
        }

        context(name = "사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendSummariesRequest(userSeq = 0L)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "친구 초대 링크 토큰 검증") {
        context(name = "영문과 숫자 32자면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendInvitationToken(token = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF")
                }
            }
        }

        context(name = "32자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendInvitationToken(token = "Ab3dE5gH")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "영문과 숫자가 아닌 문자가 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendInvitationToken(token = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1d-")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
