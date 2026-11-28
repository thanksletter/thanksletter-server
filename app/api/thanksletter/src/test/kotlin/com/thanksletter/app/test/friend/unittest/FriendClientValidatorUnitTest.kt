package com.thanksletter.app.test.friend.unittest

import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class FriendClientValidatorUnitTest : DescribeSpec(body = {
    val validator = FriendClientValidator()

    describe(name = "친구 요청 검증") {
        context(name = "받을 사용자 식별자가 1 이상이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendRequestCreateRequest(request = FriendRequestCreateRequest(receiverUserSeq = 1L))
                }
            }
        }

        context(name = "받을 사용자 식별자가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendRequestCreateRequest(request = FriendRequestCreateRequest(receiverUserSeq = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "받을 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendRequestCreateRequest(request = FriendRequestCreateRequest(receiverUserSeq = 0L))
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
        context(name = "다음 페이지 정보가 없고 조회 개수가 50이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendSummariesRequest(
                        userSeq = null,
                        cursor = Cursor(
                            index = null,
                            limit = 50
                        )
                    )
                }
            }
        }

        context(name = "다음 페이지 정보가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendSummariesRequest(
                        userSeq = null,
                        cursor = Cursor(
                            index = 0L,
                            limit = 20
                        )
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "조회 개수가 50보다 크면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendSummariesRequest(
                        userSeq = null,
                        cursor = Cursor(
                            index = null,
                            limit = 51
                        )
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "조회 개수가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendSummariesRequest(
                        userSeq = null,
                        cursor = Cursor(
                            index = null,
                            limit = 0
                        )
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "받은 친구 요청 목록 조회 요청 검증") {
        context(name = "다음 페이지 값이 없고 크기가 50이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendRequestSummariesRequest(
                        cursor = Cursor(
                            index = null,
                            limit = 50
                        )
                    )
                }
            }
        }

        context(name = "크기가 50보다 크면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendRequestSummariesRequest(
                        cursor = Cursor(
                            index = null,
                            limit = 51
                        )
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "다른 사용자 친구 목록 조회 요청 검증") {
        context(name = "사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendSummariesRequest(
                        userSeq = 0L,
                        cursor = Cursor(
                            index = null,
                            limit = 20
                        )
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
