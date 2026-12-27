package com.thanksletter.app.test.user.unittest

import com.thanksletter.app.core.user.application.dto.command.UserNotificationUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserPaperGuideUpdateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.UNDER_14_USER
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.ACCESS_DENIED_ERROR
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi.Companion.KAKAO_UNDER_14_ERROR_DESCRIPTION
import com.thanksletter.app.core.user.presentation.UserClientValidator
import com.thanksletter.app.core.user.presentation.request.ProfileImageUpdateRequest
import com.thanksletter.app.core.user.presentation.request.ProfileImageUploadRequest
import com.thanksletter.app.core.user.presentation.request.UserBlockCreateRequest
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNicknameUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNotificationUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserPaperGuideUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserStatusMessageUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserTermsAgreementCreateRequest
import com.thanksletter.domain.image.ImageFilePolicy.MAX_FILE_SIZE
import com.thanksletter.domain.notification.NotificationType.POST_IT_RECEIVED
import com.thanksletter.domain.user.PaperGuide.SHARE
import com.thanksletter.domain.user.PaperGuide.WELCOME
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.Instant

class UserClientValidatorUnitTest : DescribeSpec(body = {
    val validator = UserClientValidator()

    describe(name = "소셜 로그인 요청 검증") {
        context(name = "인가 코드와 상태 값이 있으면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateLoginCallbackRequest(
                    provider = KAKAO,
                    code = "code",
                    state = "state",
                    stateCookie = "state",
                    error = null,
                    errorDescription = null,
                    requestedAt = Instant.now()
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "인가 코드가 비어 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateLoginCallbackRequest(
                        provider = KAKAO,
                        code = " ",
                        state = "state",
                        stateCookie = "state",
                        error = null,
                        errorDescription = null,
                        requestedAt = Instant.now()
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "인가 코드가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateLoginCallbackRequest(
                        provider = KAKAO,
                        code = null,
                        state = "state",
                        stateCookie = "state",
                        error = null,
                        errorDescription = null,
                        requestedAt = Instant.now()
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "카카오가 만 14세 미만 사용자의 로그인을 거절하면") {
            it(name = "UserTypeException이 발생한다.") {
                val exception = shouldThrow<UserTypeException> {
                    validator.validateLoginCallbackRequest(
                        provider = KAKAO,
                        code = null,
                        state = "state",
                        stateCookie = "state",
                        error = ACCESS_DENIED_ERROR,
                        errorDescription = KAKAO_UNDER_14_ERROR_DESCRIPTION,
                        requestedAt = Instant.now()
                    )
                }

                exception.codeAndMessage shouldBe UNDER_14_USER
            }
        }

        context(name = "상태 값이 비어 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateLoginCallbackRequest(
                        provider = KAKAO,
                        code = "code",
                        state = "",
                        stateCookie = null,
                        error = null,
                        errorDescription = null,
                        requestedAt = Instant.now()
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "사용자 차단 요청 검증") {
        context(name = "차단할 사용자 식별자가 1 이상이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateUserBlockCreateRequest(
                    request = UserBlockCreateRequest(blockedUserSeq = 1L)
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "차단할 사용자 식별자가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserBlockCreateRequest(
                        request = UserBlockCreateRequest(blockedUserSeq = null)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "차단할 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserBlockCreateRequest(
                        request = UserBlockCreateRequest(blockedUserSeq = 0L)
                    )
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

    describe(name = "친구 목록 공개 설정 요청 검증") {
        context(name = "공개 여부가 있으면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateUserFriendListVisibilityUpdateRequest(request = UserFriendListVisibilityUpdateRequest(friendListPublic = false))

                command.shouldNotBeNull()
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

    describe(name = "알림 수신 설정 요청 검증") {
        context(name = "설정할 수 있는 알림 종류이면") {
            it(name = "Command를 반환한다.") {
                val request = UserNotificationUpdateRequest(
                    type = "POST_IT_RECEIVED",
                    enabled = false
                )
                val command = validator.validateUserNotificationUpdateRequest(request = request)

                command shouldBe UserNotificationUpdateCommand(
                    type = POST_IT_RECEIVED,
                    enabled = false
                )
            }
        }

        listOf(null, "UNKNOWN", "FRIEND_ADDED", "ROLLING_PAPER_INVITED").forEach { type ->
            context(name = "알림 종류가 ${type}이면") {
                it(name = "CommonException이 발생한다.") {
                    val exception = shouldThrow<CommonException> {
                        val request = UserNotificationUpdateRequest(
                            type = type,
                            enabled = true
                        )
                        validator.validateUserNotificationUpdateRequest(request = request)
                    }

                    exception.codeAndMessage shouldBe BAD_REQUEST
                }
            }
        }

        context(name = "수신 여부가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = UserNotificationUpdateRequest(
                        type = "NOTE_RECEIVED",
                        enabled = null
                    )
                    validator.validateUserNotificationUpdateRequest(request = request)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "롤링 페이퍼 안내 확인 요청 검증") {
        context(name = "안내 종류가 WELCOME이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateUserPaperGuideUpdateRequest(request = UserPaperGuideUpdateRequest(guide = "WELCOME"))

                command shouldBe UserPaperGuideUpdateCommand(guide = WELCOME)
            }
        }

        context(name = "안내 종류가 SHARE이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateUserPaperGuideUpdateRequest(request = UserPaperGuideUpdateRequest(guide = "SHARE"))

                command shouldBe UserPaperGuideUpdateCommand(guide = SHARE)
            }
        }

        listOf(null, "", "welcome", "UNKNOWN").forEach { guide ->
            context(name = "안내 종류가 ${guide}이면") {
                it(name = "CommonException이 발생한다.") {
                    val exception = shouldThrow<CommonException> {
                        validator.validateUserPaperGuideUpdateRequest(request = UserPaperGuideUpdateRequest(guide = guide))
                    }

                    exception.codeAndMessage shouldBe BAD_REQUEST
                }
            }
        }
    }

    describe(name = "프로필 사진 업로드 주소 발급 요청 검증") {
        context(name = "10MB 이하 JPEG 사진이면") {
            it(name = "Command를 반환한다.") {
                val request = ProfileImageUploadRequest(
                    contentType = "image/jpeg",
                    fileSize = MAX_FILE_SIZE
                )
                val command = validator.validateProfileImageUploadRequest(request = request)

                command.contentType shouldBe "image/jpeg"
                command.fileSize shouldBe MAX_FILE_SIZE
            }
        }

        context(name = "허용하지 않는 형식이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = ProfileImageUploadRequest(
                        contentType = "image/svg+xml",
                        fileSize = 10L
                    )
                    validator.validateProfileImageUploadRequest(request = request)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "10MB를 넘으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = ProfileImageUploadRequest(
                        contentType = "image/png",
                        fileSize = MAX_FILE_SIZE + 1
                    )
                    validator.validateProfileImageUploadRequest(request = request)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "프로필 사진 변경 요청 검증") {
        context(name = "파일 ID가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateProfileImageUpdateRequest(request = ProfileImageUpdateRequest(fileId = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "파일 ID 형식이 올바르지 않으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateProfileImageUpdateRequest(request = ProfileImageUpdateRequest(fileId = "../notes/photo"))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "닉네임 변경 요청 검증") {
        context(name = "앞뒤에 공백이 있으면") {
            it(name = "공백을 제거한 Command를 반환한다.") {
                val command = validator.validateUserNicknameUpdateRequest(request = UserNicknameUpdateRequest(nickname = " 지민 "))

                command.nickname shouldBe "지민"
            }
        }

        context(name = "10자이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateUserNicknameUpdateRequest(request = UserNicknameUpdateRequest(nickname = "가".repeat(n = 10)))

                command.shouldNotBeNull()
            }
        }

        context(name = "닉네임이 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserNicknameUpdateRequest(request = UserNicknameUpdateRequest(nickname = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "공백만 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserNicknameUpdateRequest(request = UserNicknameUpdateRequest(nickname = " "))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "10자를 초과하면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserNicknameUpdateRequest(request = UserNicknameUpdateRequest(nickname = "가".repeat(n = 11)))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "상태 메시지 변경 요청 검증") {
        context(name = "앞뒤에 공백이 있으면") {
            it(name = "공백을 제거한 Command를 반환한다.") {
                val command = validator.validateUserStatusMessageUpdateRequest(request = UserStatusMessageUpdateRequest(statusMessage = " 시험 기간 "))

                command.statusMessage shouldBe "시험 기간"
            }
        }

        context(name = "이모지를 포함해 30자이면") {
            it(name = "Command를 반환한다.") {
                val statusMessage = "😀".repeat(n = 30)

                val command = validator.validateUserStatusMessageUpdateRequest(request = UserStatusMessageUpdateRequest(statusMessage = statusMessage))

                command.statusMessage shouldBe statusMessage
            }
        }

        context(name = "공백만 있으면") {
            it(name = "상태 메시지가 없는 Command를 반환한다.") {
                val command = validator.validateUserStatusMessageUpdateRequest(request = UserStatusMessageUpdateRequest(statusMessage = " "))

                command.statusMessage shouldBe null
            }
        }

        context(name = "상태 메시지를 보내지 않으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserStatusMessageUpdateRequest(request = UserStatusMessageUpdateRequest(statusMessage = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "30자를 초과하면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserStatusMessageUpdateRequest(request = UserStatusMessageUpdateRequest(statusMessage = "가".repeat(n = 31)))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "약관 동의 요청 검증") {
        context(name = "서비스 이용약관과 개인정보 수집·이용 동의를 모두 보내면") {
            it(name = "두 약관을 담은 Command를 반환한다.") {
                val command = validator.validateUserTermsAgreementCreateRequest(
                    request = UserTermsAgreementCreateRequest(termsCodes = listOf(SERVICE.name, PRIVACY.name))
                )

                command.termsCodes shouldBe setOf(SERVICE, PRIVACY)
            }
        }

        context(name = "개인정보 수집·이용 동의 없이 서비스 이용약관만 보내면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserTermsAgreementCreateRequest(request = UserTermsAgreementCreateRequest(termsCodes = listOf(SERVICE.name)))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "두 약관과 함께 없는 약관 코드를 보내면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserTermsAgreementCreateRequest(
                        request = UserTermsAgreementCreateRequest(termsCodes = listOf(SERVICE.name, PRIVACY.name, "MARKETING"))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "약관 코드 목록이 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateUserTermsAgreementCreateRequest(request = UserTermsAgreementCreateRequest(termsCodes = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
