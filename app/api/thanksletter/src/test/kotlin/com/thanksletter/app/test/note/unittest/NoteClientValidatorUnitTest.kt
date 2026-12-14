package com.thanksletter.app.test.note.unittest

import com.thanksletter.app.core.note.presentation.NoteClientValidator
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.CONTENT_EMPTY_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.CONTENT_TOO_LONG_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.SIGNATURE_EMPTY_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.SIGNATURE_TOO_LONG_MESSAGE
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.SIGNATURE_MAX_LENGTH
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class NoteClientValidatorUnitTest : DescribeSpec(body = {
    val validator = NoteClientValidator()

    fun createSendRequest(
        recipientUserSeq: Long? = 2L,
        content: String? = "고마워",
        signature: String? = "지민"
    ): NoteSendRequest {
        return NoteSendRequest(
            recipientUserSeq = recipientUserSeq,
            content = content,
            signature = signature
        )
    }

    describe(name = "쪽지 발송 요청 검증") {
        context(name = "본문이 1,000자이고 서명이 10자이면") {
            it(name = "요청 값으로 Command를 반환한다.") {
                val content = "가".repeat(n = CONTENT_MAX_LENGTH)
                val signature = "나".repeat(n = SIGNATURE_MAX_LENGTH)

                val command = validator.validateNoteSendRequest(
                    request = createSendRequest(
                        content = content,
                        signature = signature
                    )
                )

                command.content shouldBe content
                command.signature shouldBe signature
            }
        }

        context(name = "서명 앞뒤에 공백이 있으면") {
            it(name = "공백을 제거한 서명으로 Command를 반환한다.") {
                val command = validator.validateNoteSendRequest(request = createSendRequest(signature = "  지민  "))

                command.signature shouldBe "지민"
            }
        }

        context(name = "본문이 이모지 1,000개이면") {
            it(name = "글자 수를 이모지 하나당 1자로 세어 Command를 반환한다.") {
                val content = "😀".repeat(n = CONTENT_MAX_LENGTH)

                val command = validator.validateNoteSendRequest(request = createSendRequest(content = content))

                command.content shouldBe content
            }
        }

        context(name = "받을 사용자 식별자가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(recipientUserSeq = null))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "받을 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(recipientUserSeq = 0L))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "본문이 없으면") {
            it(name = "본문을 입력하라는 CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(content = null))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe CONTENT_EMPTY_MESSAGE
                }
            }
        }

        context(name = "본문이 공백뿐이면") {
            it(name = "본문을 입력하라는 CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(content = "   "))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe CONTENT_EMPTY_MESSAGE
                }
            }
        }

        context(name = "본문이 1,001자이면") {
            it(name = "최대 글자 수를 넘었다는 CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(content = "가".repeat(n = CONTENT_MAX_LENGTH + 1)))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe CONTENT_TOO_LONG_MESSAGE
                }
            }
        }

        context(name = "서명이 없으면") {
            it(name = "서명을 입력하라는 CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(signature = null))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe SIGNATURE_EMPTY_MESSAGE
                }
            }
        }

        context(name = "서명이 공백뿐이면") {
            it(name = "서명을 입력하라는 CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(signature = "   "))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe SIGNATURE_EMPTY_MESSAGE
                }
            }
        }

        context(name = "서명이 11자이면") {
            it(name = "최대 글자 수를 넘었다는 CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(signature = "나".repeat(n = SIGNATURE_MAX_LENGTH + 1)))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe SIGNATURE_TOO_LONG_MESSAGE
                }
            }
        }
    }

    describe(name = "쪽지 식별자 검증") {
        context(name = "1이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateNoteSeq(noteSeq = 1L)
                }
            }
        }

        context(name = "0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSeq(noteSeq = 0L)
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
