package com.thanksletter.app.test.note.unittest

import com.thanksletter.app.core.note.presentation.NoteClientValidator
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.CONTENT_EMPTY_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.CONTENT_TOO_LONG_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.NOTE_SEQS_MAX_SIZE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.NOTE_SEQS_SIZE_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.NOTE_SEQ_INVALID_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.SIGNATURE_EMPTY_MESSAGE
import com.thanksletter.app.core.note.presentation.NoteClientValidator.Companion.SIGNATURE_TOO_LONG_MESSAGE
import com.thanksletter.app.core.note.presentation.request.NoteDraftSaveRequest
import com.thanksletter.app.core.note.presentation.request.NotePhotoUploadRequest
import com.thanksletter.app.core.note.presentation.request.NotePhotoUploadsRequest
import com.thanksletter.app.core.note.presentation.request.NoteReportRequest
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.app.core.note.presentation.request.NoteSeqsRequest
import com.thanksletter.domain.note.NotePhotoPolicy.MAX_FILE_SIZE
import com.thanksletter.domain.note.NoteReportReason.ETC
import com.thanksletter.domain.note.NoteReportReason.SPAM
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.SIGNATURE_MAX_LENGTH
import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity.Companion.DETAIL_MAX_LENGTH
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class NoteClientValidatorUnitTest : DescribeSpec(body = {
    val validator = NoteClientValidator()
    val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"

    fun createSendRequest(
        recipientUserSeq: Long? = 2L,
        content: String? = "고마워",
        signature: String? = "지민",
        fileIds: List<String>? = null
    ): NoteSendRequest {
        return NoteSendRequest(
            recipientUserSeq = recipientUserSeq,
            content = content,
            signature = signature,
            fileIds = fileIds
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

        context(name = "같은 사진 fileId가 두 번 들어 있으면") {
            it(name = "하나로 합친 fileId 목록으로 Command를 반환한다.") {
                val command = validator.validateNoteSendRequest(request = createSendRequest(fileIds = listOf(FILE_ID, FILE_ID)))

                command.fileIds shouldBe listOf(FILE_ID)
            }
        }

        context(name = "서로 다른 사진 fileId가 4개이면") {
            it(name = "CommonException이 발생한다.") {
                val fileIds = (1..4).map { "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6$it" }

                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(fileIds = fileIds))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
                exception.detailMessage shouldBe "사진은 3장까지 첨부할 수 있습니다."
            }
        }

        context(name = "사진 fileId가 UUID 형식이 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSendRequest(request = createSendRequest(fileIds = listOf("../photo.png")))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
                exception.detailMessage shouldBe "사진 파일 ID 형식이 올바르지 않습니다."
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

    describe(name = "받은 쪽지 삭제 요청 검증") {
        val trashedAt = Instant.parse("2026-12-03T12:00:00Z")

        context(name = "같은 쪽지 식별자가 두 번 들어 있으면") {
            it(name = "하나로 합친 식별자로 Command를 반환한다.") {
                val command = validator.validateNoteRemoveRequest(
                    request = NoteSeqsRequest(noteSeqs = listOf(1L, 2L, 1L)),
                    trashedAt = trashedAt
                )

                command.noteSeqs shouldBe listOf(1L, 2L)
            }
        }

        context(name = "서로 다른 쪽지 식별자가 50개이면") {
            it(name = "50개 식별자로 Command를 반환한다.") {
                val noteSeqs = (1L..NOTE_SEQS_MAX_SIZE).toList()

                val command = validator.validateNoteRemoveRequest(
                    request = NoteSeqsRequest(noteSeqs = noteSeqs),
                    trashedAt = trashedAt
                )

                command.noteSeqs shouldBe noteSeqs
            }
        }

        context(name = "쪽지 식별자 목록이 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteRemoveRequest(
                        request = NoteSeqsRequest(noteSeqs = null),
                        trashedAt = trashedAt
                    )
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe NOTE_SEQS_SIZE_MESSAGE
                }
            }
        }

        context(name = "쪽지 식별자 목록이 비어 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteRemoveRequest(
                        request = NoteSeqsRequest(noteSeqs = emptyList()),
                        trashedAt = trashedAt
                    )
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe NOTE_SEQS_SIZE_MESSAGE
                }
            }
        }

        context(name = "서로 다른 쪽지 식별자가 51개이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteRemoveRequest(
                        request = NoteSeqsRequest(noteSeqs = (1L..NOTE_SEQS_MAX_SIZE + 1).toList()),
                        trashedAt = trashedAt
                    )
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe NOTE_SEQS_SIZE_MESSAGE
                }
            }
        }

        context(name = "쪽지 식별자 중 0이 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteRemoveRequest(
                        request = NoteSeqsRequest(noteSeqs = listOf(1L, 0L)),
                        trashedAt = trashedAt
                    )
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe NOTE_SEQ_INVALID_MESSAGE
                }
            }
        }

        context(name = "서로 다른 쪽지 식별자 2개 중 하나가 음수이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteRemoveRequest(
                        request = NoteSeqsRequest(noteSeqs = listOf(1L, -1L)),
                        trashedAt = trashedAt
                    )
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe NOTE_SEQ_INVALID_MESSAGE
                }
            }
        }
    }

    describe(name = "휴지통 쪽지 복원 요청 검증") {
        context(name = "같은 쪽지 식별자가 두 번 들어 있으면") {
            it(name = "하나로 합친 식별자 목록을 반환한다.") {
                val command = validator.validateNoteRestoreRequest(
                    request = NoteSeqsRequest(noteSeqs = listOf(3L, 3L)),
                    restoredAt = Instant.parse("2026-12-10T00:00:00Z")
                )

                command.noteSeqs shouldBe listOf(3L)
            }
        }

        context(name = "쪽지 식별자 목록이 비어 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteRestoreRequest(
                        request = NoteSeqsRequest(noteSeqs = emptyList()),
                        restoredAt = Instant.parse("2026-12-10T00:00:00Z")
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "쪽지 검색어 검증") {
        context(name = "앞뒤에 공백이 있으면") {
            it(name = "공백을 제거한 검색어를 반환한다.") {
                validator.validateNoteSearchKeyword(keyword = "  늘 고마워  ") shouldBe "늘 고마워"
            }
        }

        context(name = "검색어가 이모지 50개이면") {
            it(name = "검색어를 그대로 반환한다.") {
                val keyword = "😀".repeat(n = NoteClientValidator.KEYWORD_MAX_LENGTH)

                validator.validateNoteSearchKeyword(keyword = keyword) shouldBe keyword
            }
        }

        context(name = "검색어가 없거나 공백뿐이면") {
            it(name = "검색어 입력 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                listOf(null, "", "   ").forEach { keyword ->
                    val exception = shouldThrow<CommonException> {
                        validator.validateNoteSearchKeyword(keyword = keyword)
                    }

                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe NoteClientValidator.KEYWORD_EMPTY_MESSAGE
                }
            }
        }

        context(name = "검색어가 51자이면") {
            it(name = "검색어 길이 안내 메시지와 함께 BAD_REQUEST 예외가 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteSearchKeyword(keyword = "가".repeat(n = NoteClientValidator.KEYWORD_MAX_LENGTH + 1))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
                exception.detailMessage shouldBe NoteClientValidator.KEYWORD_TOO_LONG_MESSAGE
            }
        }
    }

    describe(name = "임시 저장한 쪽지 식별자 검증") {
        context(name = "UUID 형식이 아니면") {
            it(name = "BAD_REQUEST 예외가 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNoteDraftId(draftId = "invalid")
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
                exception.detailMessage shouldBe NoteClientValidator.INVALID_DRAFT_MESSAGE
            }
        }

        context(name = "대문자 UUID이면") {
            it(name = "소문자로 변환한다.") {
                val draftId = validator.validateNoteDraftId(draftId = "615D7027-7DC2-49B7-A952-9E341FB39337")

                draftId shouldBe "615d7027-7dc2-49b7-a952-9e341fb39337"
            }
        }
    }

    describe(name = "쪽지 임시 저장 요청 검증") {
        val savedAt = Instant.parse("2026-12-05T12:00:00Z")
        val draftId = "615d7027-7dc2-49b7-a952-9e341fb39337"

        it(name = "작성 중인 쪽지 식별자가 없거나 잘못되면 저장할 수 없다.") {
            listOf(null, "invalid").forEach { invalid ->
                val exception = shouldThrow<CommonException> {
                    val request = NoteDraftSaveRequest(
                        draftId = invalid,
                        recipientUserSeq = null,
                        content = null,
                        signature = null,
                        fileIds = null
                    )
                    validator.validateNoteDraftSaveRequest(
                        request = request,
                        savedAt = savedAt
                    )
                }
                exception.detailMessage shouldBe NoteClientValidator.INVALID_DRAFT_MESSAGE
            }
        }

        context(name = "받는 사람, 본문, 서명이 모두 없으면") {
            it(name = "빈 본문과 서명 없이 Command를 반환한다.") {
                val request = NoteDraftSaveRequest(
                    draftId = draftId,
                    recipientUserSeq = null,
                    content = null,
                    signature = null,
                    fileIds = null
                )
                val command = validator.validateNoteDraftSaveRequest(
                    request = request,
                    savedAt = savedAt
                )

                command.recipientUserSeq shouldBe null
                command.content shouldBe ""
                command.signature shouldBe null
            }
        }

        context(name = "서명이 공백뿐이면") {
            it(name = "서명 없이 Command를 반환한다.") {
                val request = NoteDraftSaveRequest(
                    draftId = draftId,
                    recipientUserSeq = 2L,
                    content = "고마워",
                    signature = "   ",
                    fileIds = null
                )
                val command = validator.validateNoteDraftSaveRequest(
                    request = request,
                    savedAt = savedAt
                )

                command.signature shouldBe null
            }
        }

        context(name = "받을 사용자 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = NoteDraftSaveRequest(
                        draftId = draftId,
                        recipientUserSeq = 0L,
                        content = "고마워",
                        signature = null,
                        fileIds = null
                    )
                    validator.validateNoteDraftSaveRequest(
                        request = request,
                        savedAt = savedAt
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "본문이 1,001자이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = NoteDraftSaveRequest(
                        draftId = draftId,
                        recipientUserSeq = null,
                        content = "가".repeat(n = CONTENT_MAX_LENGTH + 1),
                        signature = null,
                        fileIds = null
                    )
                    validator.validateNoteDraftSaveRequest(
                        request = request,
                        savedAt = savedAt
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
                exception.detailMessage shouldBe CONTENT_TOO_LONG_MESSAGE
            }
        }

        context(name = "서명이 11자이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = NoteDraftSaveRequest(
                        draftId = draftId,
                        recipientUserSeq = null,
                        content = "고마워",
                        signature = "나".repeat(n = SIGNATURE_MAX_LENGTH + 1),
                        fileIds = null
                    )
                    validator.validateNoteDraftSaveRequest(
                        request = request,
                        savedAt = savedAt
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
                exception.detailMessage shouldBe SIGNATURE_TOO_LONG_MESSAGE
            }
        }
    }

    describe(name = "쪽지 신고 요청 검증") {
        val reportedAt = Instant.parse("2026-12-06T12:00:00Z")

        context(name = "스팸 사유에 신고 내용이 없으면") {
            it(name = "신고 내용 없이 Command를 반환한다.") {
                val request = NoteReportRequest(
                    reasonCode = SPAM,
                    detail = null
                )
                val command = validator.validateNoteReportRequest(
                    noteSeq = 1L,
                    request = request,
                    reportedAt = reportedAt
                )

                command.reasonCode shouldBe SPAM
                command.detail shouldBe null
            }
        }

        context(name = "기타 사유에 신고 내용이 500자이면") {
            it(name = "신고 내용과 함께 Command를 반환한다.") {
                val detail = "가".repeat(n = DETAIL_MAX_LENGTH)

                val request = NoteReportRequest(
                    reasonCode = ETC,
                    detail = detail
                )
                val command = validator.validateNoteReportRequest(
                    noteSeq = 1L,
                    request = request,
                    reportedAt = reportedAt
                )

                command.detail shouldBe detail
            }
        }

        context(name = "신고 사유가 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = NoteReportRequest(
                        reasonCode = null,
                        detail = null
                    )
                    validator.validateNoteReportRequest(
                        noteSeq = 1L,
                        request = request,
                        reportedAt = reportedAt
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "기타 사유에 신고 내용이 공백뿐이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = NoteReportRequest(
                        reasonCode = ETC,
                        detail = "   "
                    )
                    validator.validateNoteReportRequest(
                        noteSeq = 1L,
                        request = request,
                        reportedAt = reportedAt
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "신고 내용이 501자이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = NoteReportRequest(
                        reasonCode = SPAM,
                        detail = "가".repeat(n = DETAIL_MAX_LENGTH + 1)
                    )
                    validator.validateNoteReportRequest(
                        noteSeq = 1L,
                        request = request,
                        reportedAt = reportedAt
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "쪽지 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    val request = NoteReportRequest(
                        reasonCode = SPAM,
                        detail = null
                    )
                    validator.validateNoteReportRequest(
                        noteSeq = 0L,
                        request = request,
                        reportedAt = reportedAt
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }

    describe(name = "쪽지 사진 업로드 주소 발급 요청 검증") {
        fun createPhoto(
            contentType: String? = "image/jpeg",
            fileSize: Long? = 1_024L
        ): NotePhotoUploadRequest {
            return NotePhotoUploadRequest(
                contentType = contentType,
                fileSize = fileSize
            )
        }

        context(name = "10MB WebP 사진 3장이면") {
            it(name = "사진마다 Command를 반환한다.") {
                val request = NotePhotoUploadsRequest(
                    photos = (1..3).map {
                        createPhoto(
                            contentType = "image/webp",
                            fileSize = MAX_FILE_SIZE
                        )
                    }
                )
                val commands = validator.validateNotePhotoUploadsRequest(request = request)

                commands.size shouldBe 3
            }
        }

        context(name = "사진이 4장이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNotePhotoUploadsRequest(request = NotePhotoUploadsRequest(photos = (1..4).map { createPhoto() }))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "사진 목록이 비어 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNotePhotoUploadsRequest(request = NotePhotoUploadsRequest(photos = emptyList()))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "GIF 사진이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNotePhotoUploadsRequest(request = NotePhotoUploadsRequest(photos = listOf(createPhoto(contentType = "image/gif"))))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "10MB보다 1바이트 큰 사진이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateNotePhotoUploadsRequest(request = NotePhotoUploadsRequest(photos = listOf(createPhoto(fileSize = MAX_FILE_SIZE + 1))))
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
