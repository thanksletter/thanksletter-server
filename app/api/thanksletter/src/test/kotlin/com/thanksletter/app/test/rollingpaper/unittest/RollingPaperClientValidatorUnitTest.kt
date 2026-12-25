package com.thanksletter.app.test.rollingpaper.unittest

import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperInvitationCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperJoinRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItLayoutUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItReportRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperUpdateRequest
import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportReason.ETC
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.Instant

class RollingPaperClientValidatorUnitTest : DescribeSpec(body = {
    val validator = RollingPaperClientValidator()
    val groupCreateRequest = RollingPaperCreateRequest(
        paperType = GROUP,
        title = "개발팀 송년회",
        description = null,
        backgroundColor = CREAM,
        backgroundPattern = DOTS,
        password = null
    )
    val rollingPaperId = "rpAbc12345"
    val updateRequest = RollingPaperUpdateRequest(
        title = "개발팀 송년회",
        description = null,
        backgroundColor = CREAM,
        backgroundPattern = DOTS
    )

    val postItCreateRequest = RollingPaperPostItCreateRequest(
        anonymous = false,
        authorName = null,
        content = "올해도 고마웠어",
        colorCode = PINK,
        displayStyle = NOTE,
        textSize = L,
        positionX = 0,
        positionY = 0,
        width = 220,
        height = 140,
        rotation = 180
    )

    describe(name = "포스트잇 아이디 형식 검증") {
        context(name = "영문 대소문자와 숫자 10자면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validatePostItId(postItId = "aB3xK9pQ2m")
                }
            }
        }

        context(name = "10자보다 짧으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validatePostItId(postItId = "aB3xK9pQ2")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "10자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validatePostItId(postItId = "aB3xK9pQ2mZ")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "영문과 숫자가 아닌 문자가 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validatePostItId(postItId = "aB3xK9pQ2-")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "롤링 페이퍼 아이디 형식 검증") {
        context(name = "영문 대소문자와 숫자 10자면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateRollingPaperId(rollingPaperId = "rpAbc12345")
                }
            }
        }

        context(name = "10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperId(rollingPaperId = "rpAbc1234")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "롤링 페이퍼 멤버 내보내기 요청 검증") {
        context(name = "롤링 페이퍼 아이디가 영문 대소문자와 숫자 10자이고 멤버 식별자가 1 이상이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateRollingPaperMemberRemoveRequest(
                        rollingPaperId = "rpAbc12345",
                        memberUserSeq = 1L
                    )
                }
            }
        }

        context(name = "롤링 페이퍼 아이디가 10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperMemberRemoveRequest(
                        rollingPaperId = "rpAbc1234",
                        memberUserSeq = 1L
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "멤버 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperMemberRemoveRequest(
                        rollingPaperId = "rpAbc12345",
                        memberUserSeq = 0L
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "롤링 페이퍼 그룹 초대 취소 요청 검증") {
        context(name = "롤링 페이퍼 아이디가 영문 대소문자와 숫자 10자이고 초대받은 사용자 식별자가 1 이상이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateRollingPaperInvitationCancelRequest(
                        rollingPaperId = "rpAbc12345",
                        inviteeUserSeq = 1L
                    )
                }
            }
        }

        context(name = "롤링 페이퍼 아이디가 10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperInvitationCancelRequest(
                        rollingPaperId = "rpAbc1234",
                        inviteeUserSeq = 1L
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "초대받은 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperInvitationCancelRequest(
                        rollingPaperId = "rpAbc12345",
                        inviteeUserSeq = 0L
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "롤링 페이퍼 그룹 초대 요청 검증") {
        context(name = "롤링 페이퍼 아이디가 영문 대소문자와 숫자 10자이고 초대할 사용자 식별자가 1 이상이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperInvitationCreateRequest(
                    rollingPaperId = "rpAbc12345",
                    request = RollingPaperInvitationCreateRequest(inviteeUserSeq = 1L)
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "롤링 페이퍼 아이디가 10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperInvitationCreateRequest(
                        rollingPaperId = "rpAbc1234",
                        request = RollingPaperInvitationCreateRequest(inviteeUserSeq = 1L)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "초대할 사용자 식별자가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperInvitationCreateRequest(
                        rollingPaperId = "rpAbc12345",
                        request = RollingPaperInvitationCreateRequest(inviteeUserSeq = null)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "초대할 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperInvitationCreateRequest(
                        rollingPaperId = "rpAbc12345",
                        request = RollingPaperInvitationCreateRequest(inviteeUserSeq = 0L)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "롤링 페이퍼 생성 요청 검증") {
        context(name = "제목이 20자이고 비밀번호가 숫자 4자리면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperCreateRequest(
                    userSeq = 1L,
                    request = groupCreateRequest.copy(
                        title = "가".repeat(n = 20),
                        password = "0123"
                    )
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "제목이 공백이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperCreateRequest(
                        userSeq = 1L,
                        request = groupCreateRequest.copy(title = " ")
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "제목이 20자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperCreateRequest(
                        userSeq = 1L,
                        request = groupCreateRequest.copy(title = "가".repeat(n = 21))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "설명이 40자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperCreateRequest(
                        userSeq = 1L,
                        request = groupCreateRequest.copy(description = "가".repeat(n = 41))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "비밀번호가 숫자 4자리가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperCreateRequest(
                        userSeq = 1L,
                        request = groupCreateRequest.copy(password = "12a4")
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "나에게 받기면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperCreateRequest(
                    userSeq = 1L,
                    request = groupCreateRequest.copy(paperType = PERSONAL)
                )

                command.paperType shouldBe PERSONAL
            }
        }
    }

    describe(name = "롤링 페이퍼 수정 요청 검증") {
        context(name = "아이디가 10자이고 제목이 20자면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperUpdateRequest(
                    rollingPaperId = rollingPaperId,
                    request = updateRequest.copy(title = "가".repeat(n = 20))
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "제목이 이모지 20개면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperUpdateRequest(
                    rollingPaperId = rollingPaperId,
                    request = updateRequest.copy(title = "🎉".repeat(n = 20))
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "제목이 이모지 21개면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperUpdateRequest(
                        rollingPaperId = rollingPaperId,
                        request = updateRequest.copy(title = "🎉".repeat(n = 21))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "아이디가 10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperUpdateRequest(
                        rollingPaperId = "rpAbc1234",
                        request = updateRequest
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "제목이 공백이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperUpdateRequest(
                        rollingPaperId = rollingPaperId,
                        request = updateRequest.copy(title = " ")
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "설명이 40자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperUpdateRequest(
                        rollingPaperId = rollingPaperId,
                        request = updateRequest.copy(description = "가".repeat(n = 41))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "포스트잇 작성 요청 검증") {
        context(name = "내용이 300자이고 위치가 0, 회전이 180이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperPostItCreateRequest(
                    rollingPaperId = rollingPaperId,
                    request = postItCreateRequest.copy(content = "가".repeat(n = 300))
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "내용이 공백이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItCreateRequest(
                        rollingPaperId = rollingPaperId,
                        request = postItCreateRequest.copy(content = " ")
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "내용이 300자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItCreateRequest(
                        rollingPaperId = rollingPaperId,
                        request = postItCreateRequest.copy(content = "가".repeat(n = 301))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "작성자 이름이 10자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItCreateRequest(
                        rollingPaperId = rollingPaperId,
                        request = postItCreateRequest.copy(authorName = "가".repeat(n = 11))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "너비가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItCreateRequest(
                        rollingPaperId = rollingPaperId,
                        request = postItCreateRequest.copy(width = 0)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "회전 각도가 180보다 크면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItCreateRequest(
                        rollingPaperId = rollingPaperId,
                        request = postItCreateRequest.copy(rotation = 181)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "포스트잇 수정 요청 검증") {
        val postItUpdateRequest = RollingPaperPostItUpdateRequest(
            content = "내년에도 잘 부탁해",
            colorCode = PINK,
            displayStyle = NOTE,
            textSize = L,
            width = 1,
            height = 1
        )

        context(name = "내용이 300자이고 크기가 1이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperPostItUpdateRequest(
                    postItId = "aB3xK9pQ2m",
                    request = postItUpdateRequest.copy(content = "가".repeat(n = 300))
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "내용이 공백이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = postItUpdateRequest.copy(content = " ")
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "포스트잇 아이디가 10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItUpdateRequest(
                        postItId = "aB3xK9pQ2",
                        request = postItUpdateRequest
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "내용이 300자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = postItUpdateRequest.copy(content = "가".repeat(n = 301))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "너비가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = postItUpdateRequest.copy(width = 0)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "높이가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = postItUpdateRequest.copy(height = 0)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "포스트잇 배치 변경 요청 검증") {
        val layoutUpdateRequest = RollingPaperPostItLayoutUpdateRequest(
            positionX = 0,
            positionY = 0,
            rotation = 180
        )

        context(name = "위치가 0이고 회전 각도가 180이면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperPostItLayoutUpdateRequest(
                    postItId = "aB3xK9pQ2m",
                    request = layoutUpdateRequest
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "포스트잇 아이디가 10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItLayoutUpdateRequest(
                        postItId = "aB3xK9pQ2",
                        request = layoutUpdateRequest
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "위치나 회전 각도가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItLayoutUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = layoutUpdateRequest.copy(rotation = null)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "가로 위치가 음수면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItLayoutUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = layoutUpdateRequest.copy(positionX = -1)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "세로 위치가 음수면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItLayoutUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = layoutUpdateRequest.copy(positionY = -1)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "회전 각도가 180보다 크면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItLayoutUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = layoutUpdateRequest.copy(rotation = 181)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "회전 각도가 -180보다 작으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItLayoutUpdateRequest(
                        postItId = "aB3xK9pQ2m",
                        request = layoutUpdateRequest.copy(rotation = -181)
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "포스트잇 신고 요청 검증") {
        val reportRequest = RollingPaperPostItReportRequest(
            reasonCode = ETC,
            detail = "가".repeat(n = 500)
        )

        context(name = "상세 내용이 500자면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperPostItReportRequest(
                    postItId = "aB3xK9pQ2m",
                    request = reportRequest
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "상세 내용이 이모지 500자면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperPostItReportRequest(
                    postItId = "aB3xK9pQ2m",
                    request = reportRequest.copy(detail = "😀".repeat(n = 500))
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "상세 내용이 없으면") {
            it(name = "Command를 반환한다.") {
                val command = validator.validateRollingPaperPostItReportRequest(
                    postItId = "aB3xK9pQ2m",
                    request = reportRequest.copy(detail = null)
                )

                command.shouldNotBeNull()
            }
        }

        context(name = "포스트잇 아이디가 10자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItReportRequest(
                        postItId = "aB3xK9pQ2",
                        request = reportRequest
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "상세 내용이 500자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperPostItReportRequest(
                        postItId = "aB3xK9pQ2m",
                        request = reportRequest.copy(detail = "가".repeat(n = 501))
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "공유 링크 토큰 형식 검증") {
        context(name = "영문과 숫자 32자면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateShareToken(shareToken = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF")
                }
            }
        }

        context(name = "32자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateShareToken(shareToken = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1d")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "롤링 페이퍼 초대 식별자 검증") {
        context(name = "양수면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateRollingPaperInvitationSeq(invitationSeq = 1L)
                }
            }
        }

        context(name = "0 이하면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperInvitationSeq(invitationSeq = 0L)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "친구 사용자 식별자 검증") {
        context(name = "양수면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateFriendUserSeq(friendUserSeq = 1L)
                }
            }
        }

        context(name = "0 이하면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateFriendUserSeq(friendUserSeq = 0L)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "공유 링크 참여 요청 검증") {
        context(name = "비밀번호가 없거나 숫자 4자리면") {
            it(name = "참여 명령을 반환한다.") {
                val command = validator.validateRollingPaperJoinRequest(
                    shareToken = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF",
                    request = RollingPaperJoinRequest(password = "1234"),
                    joinedAt = Instant.parse("2026-12-21T12:00:00Z")
                )

                command.password shouldBe "1234"
            }
        }

        context(name = "비밀번호가 숫자 4자리가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateRollingPaperJoinRequest(
                        shareToken = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF",
                        request = RollingPaperJoinRequest(password = "12a4"),
                        joinedAt = Instant.parse("2026-12-21T12:00:00Z")
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
