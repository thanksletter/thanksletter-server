package com.thanksletter.app.test.guestnote.unittest

import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.CONTENT_EMPTY_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.CONTENT_TOO_LONG_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.GUEST_NOTE_SEQ_INVALID_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.LINK_TOKEN_INVALID_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.PASSWORD_EMPTY_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.PASSWORD_LENGTH_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.PASSWORD_MAX_LENGTH
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.PASSWORD_MIN_LENGTH
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.PASSWORD_WHITESPACE_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.SIGNATURE_EMPTY_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator.Companion.SIGNATURE_TOO_LONG_MESSAGE
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteAcceptRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteOpenRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteSendRequest
import com.thanksletter.app.core.image.presentation.PhotoFileIdsValidator.FILE_IDS_TOO_MANY_MESSAGE
import com.thanksletter.app.core.image.presentation.PhotoFileIdsValidator.FILE_ID_INVALID_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.INVALID_DRAFT_MESSAGE
import com.thanksletter.domain.note.NotePhotoPolicy.MAX_COUNT
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.LINK_TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.SIGNATURE_MAX_LENGTH
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class GuestNoteClientValidatorUnitTest : DescribeSpec(body = {
    val validator = GuestNoteClientValidator(noteClientValidator = NoteClientValidator())
    val sentAt = Instant.parse("2026-12-19T12:00:00Z")
    val fileId = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"

    fun createRequest(
        content: String? = "고마워",
        signature: String? = "지민",
        password: String? = "pass1234",
        fileIds: List<String>? = null,
        draftId: String? = null
    ): GuestNoteSendRequest {
        return GuestNoteSendRequest(
            content = content,
            signature = signature,
            password = password,
            fileIds = fileIds,
            draftId = draftId
        )
    }

    fun shouldRejectWith(
        request: GuestNoteSendRequest,
        message: String
    ) {
        val exception = shouldThrow<CommonException> {
            validator.validateGuestNoteSendRequest(
                request = request,
                sentAt = sentAt
            )
        }

        assertSoftly {
            exception.codeAndMessage shouldBe BAD_REQUEST
            exception.detailMessage shouldBe message
        }
    }

    fun shouldRejectOpenWith(
        linkToken: String,
        request: GuestNoteOpenRequest,
        message: String
    ) {
        val exception = shouldThrow<CommonException> {
            validator.validateGuestNoteOpenRequest(
                linkToken = linkToken,
                request = request,
                openedAt = sentAt
            )
        }

        assertSoftly {
            exception.codeAndMessage shouldBe BAD_REQUEST
            exception.detailMessage shouldBe message
        }
    }

    fun shouldRejectAcceptWith(
        linkToken: String,
        request: GuestNoteAcceptRequest,
        message: String
    ) {
        val exception = shouldThrow<CommonException> {
            validator.validateGuestNoteAcceptRequest(
                linkToken = linkToken,
                request = request,
                acceptedAt = sentAt
            )
        }

        assertSoftly {
            exception.codeAndMessage shouldBe BAD_REQUEST
            exception.detailMessage shouldBe message
        }
    }

    describe(name = "비회원 쪽지 발송 요청 검증") {
        context(name = "값이 모두 올바르고 서명 앞뒤에 공백이 있으면") {
            it(name = "서명의 공백을 지운 Command를 반환한다.") {
                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(signature = "  지민  "),
                    sentAt = sentAt
                )

                assertSoftly {
                    command.content shouldBe "고마워"
                    command.signature shouldBe "지민"
                    command.password shouldBe "pass1234"
                    command.fileIds shouldBe emptyList()
                    command.sentAt shouldBe sentAt
                    command.draftId shouldBe null
                }
            }
        }

        context(name = "본문이 이모지 1,000개이면") {
            it(name = "요청 값으로 Command를 반환한다.") {
                val content = "😀".repeat(n = CONTENT_MAX_LENGTH)

                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(content = content),
                    sentAt = sentAt
                )

                command.content shouldBe content
            }
        }

        context(name = "비밀번호가 4자이면") {
            it(name = "요청 값으로 Command를 반환한다.") {
                val password = "a".repeat(n = PASSWORD_MIN_LENGTH)

                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(password = password),
                    sentAt = sentAt
                )

                command.password shouldBe password
            }
        }

        context(name = "비밀번호가 20자이면") {
            it(name = "요청 값으로 Command를 반환한다.") {
                val password = "a".repeat(n = PASSWORD_MAX_LENGTH)

                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(password = password),
                    sentAt = sentAt
                )

                command.password shouldBe password
            }
        }

        context(name = "본문이 null이면") {
            it(name = "본문 입력 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(content = null),
                    message = CONTENT_EMPTY_MESSAGE
                )
            }
        }

        context(name = "본문이 공백뿐이면") {
            it(name = "본문 입력 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(content = "   "),
                    message = CONTENT_EMPTY_MESSAGE
                )
            }
        }

        context(name = "본문이 1,001자이면") {
            it(name = "본문 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(content = "😀".repeat(n = CONTENT_MAX_LENGTH + 1)),
                    message = CONTENT_TOO_LONG_MESSAGE
                )
            }
        }

        context(name = "서명이 공백뿐이면") {
            it(name = "서명 입력 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(signature = "   "),
                    message = SIGNATURE_EMPTY_MESSAGE
                )
            }
        }

        context(name = "서명이 11자이면") {
            it(name = "서명 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(signature = "가".repeat(n = SIGNATURE_MAX_LENGTH + 1)),
                    message = SIGNATURE_TOO_LONG_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 null이면") {
            it(name = "비밀번호가 null인 Command를 반환한다.") {
                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(password = null),
                    sentAt = sentAt
                )

                command.password shouldBe null
            }
        }

        context(name = "비밀번호가 공백 4자이면") {
            it(name = "공백 사용 불가 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(password = " ".repeat(n = PASSWORD_MIN_LENGTH)),
                    message = PASSWORD_WHITESPACE_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 빈 문자열이면") {
            it(name = "비밀번호 입력 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(password = ""),
                    message = PASSWORD_EMPTY_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 3자이면") {
            it(name = "비밀번호 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(password = "a".repeat(n = PASSWORD_MIN_LENGTH - 1)),
                    message = PASSWORD_LENGTH_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 21자이면") {
            it(name = "비밀번호 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(password = "a".repeat(n = PASSWORD_MAX_LENGTH + 1)),
                    message = PASSWORD_LENGTH_MESSAGE
                )
            }
        }

        context(name = "비밀번호에 공백이 있으면") {
            it(name = "공백 사용 불가 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(password = "pass 1234"),
                    message = PASSWORD_WHITESPACE_MESSAGE
                )
            }
        }

        context(name = "비밀번호에 탭이 있으면") {
            it(name = "공백 사용 불가 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(password = "pass\t1234"),
                    message = PASSWORD_WHITESPACE_MESSAGE
                )
            }
        }

        context(name = "임시 저장 식별자가 대문자 UUID이면") {
            it(name = "소문자로 변환한 식별자로 Command를 반환한다.") {
                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(draftId = "615D7027-7DC2-49B7-A952-9E341FB39337"),
                    sentAt = sentAt
                )

                command.draftId shouldBe "615d7027-7dc2-49b7-a952-9e341fb39337"
            }
        }

        context(name = "임시 저장 식별자가 UUID 형식이 아니면") {
            it(name = "작성 중인 쪽지 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(draftId = "invalid"),
                    message = INVALID_DRAFT_MESSAGE
                )
            }
        }

        context(name = "같은 사진 fileId가 두 번 들어 있으면") {
            it(name = "중복을 제거한 fileIds로 Command를 반환한다.") {
                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(fileIds = listOf(fileId, fileId)),
                    sentAt = sentAt
                )

                command.fileIds shouldBe listOf(fileId)
            }
        }

        context(name = "서로 다른 사진 fileId가 최대 장수이면") {
            it(name = "보낸 순서대로 fileIds를 가진 Command를 반환한다.") {
                val fileIds = (1..MAX_COUNT).map { "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6$it" }

                val command = validator.validateGuestNoteSendRequest(
                    request = createRequest(fileIds = fileIds),
                    sentAt = sentAt
                )

                command.fileIds shouldBe fileIds
            }
        }

        context(name = "서로 다른 사진 fileId가 최대 장수보다 1개 많으면") {
            it(name = "사진 장수 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                val fileIds = (1..MAX_COUNT + 1).map { "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6$it" }

                shouldRejectWith(
                    request = createRequest(fileIds = fileIds),
                    message = FILE_IDS_TOO_MANY_MESSAGE
                )
            }
        }

        context(name = "사진 fileId가 UUID 형식이 아니면") {
            it(name = "사진 파일 ID 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectWith(
                    request = createRequest(fileIds = listOf("../photo.png")),
                    message = FILE_ID_INVALID_MESSAGE
                )
            }
        }
    }

    describe(name = "비회원 쪽지 열람 요청 검증") {
        val linkToken = "aB3dE5fG7hJ9kL2mN4pQ6rS8tU0vW1xY"

        context(name = "링크 토큰이 영문과 숫자 32자이고 비밀번호가 올바르면") {
            it(name = "요청 값으로 Command를 반환한다.") {
                val command = validator.validateGuestNoteOpenRequest(
                    linkToken = linkToken,
                    request = GuestNoteOpenRequest(password = "pass1234"),
                    openedAt = sentAt
                )

                assertSoftly {
                    command.linkToken shouldBe linkToken
                    command.password shouldBe "pass1234"
                    command.openedAt shouldBe sentAt
                }
            }
        }

        context(name = "링크 토큰이 31자이면") {
            it(name = "링크 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectOpenWith(
                    linkToken = "a".repeat(n = LINK_TOKEN_LENGTH - 1),
                    request = GuestNoteOpenRequest(password = "pass1234"),
                    message = LINK_TOKEN_INVALID_MESSAGE
                )
            }
        }

        context(name = "링크 토큰에 영문과 숫자가 아닌 문자가 있으면") {
            it(name = "링크 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectOpenWith(
                    linkToken = "a".repeat(n = LINK_TOKEN_LENGTH - 1) + "-",
                    request = GuestNoteOpenRequest(password = "pass1234"),
                    message = LINK_TOKEN_INVALID_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 null이면") {
            it(name = "비밀번호가 null인 Command를 반환한다.") {
                val command = validator.validateGuestNoteOpenRequest(
                    linkToken = linkToken,
                    request = GuestNoteOpenRequest(password = null),
                    openedAt = sentAt
                )

                command.password shouldBe null
            }
        }

        context(name = "비밀번호가 빈 문자열이면") {
            it(name = "비밀번호 입력 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectOpenWith(
                    linkToken = linkToken,
                    request = GuestNoteOpenRequest(password = ""),
                    message = PASSWORD_EMPTY_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 3자이면") {
            it(name = "비밀번호 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectOpenWith(
                    linkToken = linkToken,
                    request = GuestNoteOpenRequest(password = "a".repeat(n = PASSWORD_MIN_LENGTH - 1)),
                    message = PASSWORD_LENGTH_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 21자이면") {
            it(name = "비밀번호 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectOpenWith(
                    linkToken = linkToken,
                    request = GuestNoteOpenRequest(password = "a".repeat(n = PASSWORD_MAX_LENGTH + 1)),
                    message = PASSWORD_LENGTH_MESSAGE
                )
            }
        }

        context(name = "비밀번호에 공백이 있으면") {
            it(name = "공백 사용 불가 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectOpenWith(
                    linkToken = linkToken,
                    request = GuestNoteOpenRequest(password = "pass 1234"),
                    message = PASSWORD_WHITESPACE_MESSAGE
                )
            }
        }
    }

    describe(name = "비회원 쪽지 답장하기 요청 검증") {
        val linkToken = "aB3dE5fG7hJ9kL2mN4pQ6rS8tU0vW1xY"

        context(name = "링크 토큰이 영문과 숫자 32자이고 비밀번호가 올바르면") {
            it(name = "요청 값으로 Command를 반환한다.") {
                val command = validator.validateGuestNoteAcceptRequest(
                    linkToken = linkToken,
                    request = GuestNoteAcceptRequest(password = "pass1234"),
                    acceptedAt = sentAt
                )

                assertSoftly {
                    command.linkToken shouldBe linkToken
                    command.password shouldBe "pass1234"
                    command.acceptedAt shouldBe sentAt
                }
            }
        }

        context(name = "링크 토큰이 31자이면") {
            it(name = "링크 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectAcceptWith(
                    linkToken = "a".repeat(n = LINK_TOKEN_LENGTH - 1),
                    request = GuestNoteAcceptRequest(password = "pass1234"),
                    message = LINK_TOKEN_INVALID_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 null이면") {
            it(name = "비밀번호가 null인 Command를 반환한다.") {
                val command = validator.validateGuestNoteAcceptRequest(
                    linkToken = linkToken,
                    request = GuestNoteAcceptRequest(password = null),
                    acceptedAt = sentAt
                )

                command.password shouldBe null
            }
        }

        context(name = "비밀번호가 빈 문자열이면") {
            it(name = "비밀번호 입력 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectAcceptWith(
                    linkToken = linkToken,
                    request = GuestNoteAcceptRequest(password = ""),
                    message = PASSWORD_EMPTY_MESSAGE
                )
            }
        }

        context(name = "비밀번호가 3자이면") {
            it(name = "비밀번호 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectAcceptWith(
                    linkToken = linkToken,
                    request = GuestNoteAcceptRequest(password = "a".repeat(n = PASSWORD_MIN_LENGTH - 1)),
                    message = PASSWORD_LENGTH_MESSAGE
                )
            }
        }

        context(name = "비밀번호에 공백이 있으면") {
            it(name = "공백 사용 불가 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                shouldRejectAcceptWith(
                    linkToken = linkToken,
                    request = GuestNoteAcceptRequest(password = "pass 1234"),
                    message = PASSWORD_WHITESPACE_MESSAGE
                )
            }
        }
    }

    describe(name = "비회원 쪽지 식별자 검증") {
        listOf(0L, -1L).forEach { guestNoteSeq ->
            context(name = "비회원 쪽지 식별자가 ${guestNoteSeq}이면") {
                it(name = "쪽지 오류 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                    val exception = shouldThrow<CommonException> {
                        validator.validateGuestNoteSeq(guestNoteSeq = guestNoteSeq)
                    }

                    assertSoftly {
                        exception.codeAndMessage shouldBe BAD_REQUEST
                        exception.detailMessage shouldBe GUEST_NOTE_SEQ_INVALID_MESSAGE
                    }
                }
            }
        }
    }
})
