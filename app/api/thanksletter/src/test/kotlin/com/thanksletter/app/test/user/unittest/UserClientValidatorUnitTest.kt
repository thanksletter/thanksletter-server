package com.thanksletter.app.test.user.unittest

import com.thanksletter.app.core.user.presentation.UserClientValidator
import com.thanksletter.app.core.user.presentation.request.UserBlockCreateRequest
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class UserClientValidatorUnitTest : DescribeSpec(body = {
    val validator = UserClientValidator()

    describe(name = "사용자 차단 요청 검증") {
        context(name = "차단할 사용자 식별자가 1 이상이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateUserBlockCreateRequest(request = UserBlockCreateRequest(blockedUserSeq = 1L))
                }
            }
        }

        context(name = "차단할 사용자 식별자가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserBlockCreateRequest(request = UserBlockCreateRequest(blockedUserSeq = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "차단할 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserBlockCreateRequest(request = UserBlockCreateRequest(blockedUserSeq = 0L))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "차단 해제 사용자 식별자 검증") {
        context(name = "1 이상이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateBlockedUserSeq(blockedUserSeq = 1L)
                }
            }
        }

        context(name = "0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateBlockedUserSeq(blockedUserSeq = 0L)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "차단 목록 조회 요청 검증") {
        context(name = "다음 페이지 값이 없고 크기가 50이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateUserBlockSummariesRequest(
                        cursor = Cursor(
                            index = null,
                            limit = 50
                        )
                    )
                }
            }
        }

        context(name = "다음 페이지 값이 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserBlockSummariesRequest(
                        cursor = Cursor(
                            index = 0L,
                            limit = 20
                        )
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "크기가 50보다 크면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserBlockSummariesRequest(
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

    describe(name = "친구 목록 공개 설정 요청 검증") {
        context(name = "공개 여부가 있으면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateUserFriendListVisibilityUpdateRequest(request = UserFriendListVisibilityUpdateRequest(friendListPublic = false))
                }
            }
        }

        context(name = "공개 여부가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserFriendListVisibilityUpdateRequest(request = UserFriendListVisibilityUpdateRequest(friendListPublic = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "초대 링크 자동 친구 설정 요청 검증") {
        context(name = "자동 친구 여부가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserInvitationAutoFriendUpdateRequest(request = UserInvitationAutoFriendUpdateRequest(invitationAutoFriend = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
