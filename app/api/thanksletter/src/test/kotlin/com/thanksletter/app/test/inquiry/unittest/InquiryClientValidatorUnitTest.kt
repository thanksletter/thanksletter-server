package com.thanksletter.app.test.inquiry.unittest

import com.thanksletter.app.core.image.presentation.PhotoFileIdsValidator.FILE_ID_INVALID_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.CONTENT_LENGTH_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.CONTENT_MIN_LENGTH
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.FILE_IDS_TOO_MANY_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.INQUIRY_SEQ_INVALID_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.PHOTOS_SIZE_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.PHOTO_CONTENT_TYPE_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.PHOTO_FILE_SIZE_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.TITLE_EMPTY_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.TITLE_TOO_LONG_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator.Companion.TYPE_EMPTY_MESSAGE
import com.thanksletter.app.core.inquiry.presentation.request.InquiryPhotoUploadRequest
import com.thanksletter.app.core.inquiry.presentation.request.InquiryPhotoUploadsRequest
import com.thanksletter.app.core.inquiry.presentation.request.InquiryRegisterRequest
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.MAX_COUNT
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.MAX_FILE_SIZE
import com.thanksletter.domain.inquiry.InquiryType
import com.thanksletter.domain.inquiry.InquiryType.BUG
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity.Companion.TITLE_MAX_LENGTH
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class InquiryClientValidatorUnitTest : DescribeSpec(body = {
    val validator = InquiryClientValidator()

    fun createFileIds(count: Int): List<String> {
        return (1..count).map { "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6$it" }
    }

    fun createRegisterRequest(
        type: InquiryType? = BUG,
        title: String? = "사진이 올라가지 않아요",
        content: String? = "쪽지에 사진을 첨부하면 계속 실패합니다.",
        fileIds: List<String>? = null
    ): InquiryRegisterRequest {
        return InquiryRegisterRequest(
            type = type,
            title = title,
            content = content,
            fileIds = fileIds
        )
    }

    fun createPhotoUploadsRequest(
        count: Int,
        contentType: String? = "image/png",
        fileSize: Long? = 1_024L
    ): InquiryPhotoUploadsRequest {
        return InquiryPhotoUploadsRequest(
            photos = (1..count).map {
                InquiryPhotoUploadRequest(
                    contentType = contentType,
                    fileSize = fileSize
                )
            }
        )
    }

    describe(name = "문의 등록 요청 검증") {
        context(name = "제목과 내용 앞뒤에 공백이 있고 사진 fileId가 5개이면") {
            it(name = "공백을 제거한 제목과 내용으로 Command를 반환한다.") {
                val fileIds = createFileIds(count = MAX_COUNT)

                val command = validator.validateInquiryRegisterRequest(
                    request = createRegisterRequest(
                        title = "  사진 오류  ",
                        content = "  사진이 올라가지 않습니다.  ",
                        fileIds = fileIds
                    )
                )

                assertSoftly {
                    command.type shouldBe BUG
                    command.title shouldBe "사진 오류"
                    command.content shouldBe "사진이 올라가지 않습니다."
                    command.fileIds shouldBe fileIds
                }
            }
        }

        context(name = "제목이 50자이고 내용이 1,000자이면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateInquiryRegisterRequest(
                        request = createRegisterRequest(
                            title = "가".repeat(n = TITLE_MAX_LENGTH),
                            content = "나".repeat(n = CONTENT_MAX_LENGTH)
                        )
                    )
                }
            }
        }

        context(name = "사진 fileId가 없으면") {
            it(name = "빈 fileId 목록으로 Command를 반환한다.") {
                val command = validator.validateInquiryRegisterRequest(request = createRegisterRequest(fileIds = null))

                command.fileIds shouldBe emptyList()
            }
        }

        context(name = "문의 유형이 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryRegisterRequest(request = createRegisterRequest(type = null))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe TYPE_EMPTY_MESSAGE
                }
            }
        }

        context(name = "제목이 공백뿐이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryRegisterRequest(request = createRegisterRequest(title = "   "))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe TITLE_EMPTY_MESSAGE
                }
            }
        }

        context(name = "제목이 51자이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryRegisterRequest(request = createRegisterRequest(title = "가".repeat(n = TITLE_MAX_LENGTH + 1)))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe TITLE_TOO_LONG_MESSAGE
                }
            }
        }

        context(name = "공백을 제거한 내용이 9자이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryRegisterRequest(request = createRegisterRequest(content = "  ${"가".repeat(n = CONTENT_MIN_LENGTH - 1)}  "))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe CONTENT_LENGTH_MESSAGE
                }
            }
        }

        context(name = "내용이 1,001자이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryRegisterRequest(request = createRegisterRequest(content = "가".repeat(n = CONTENT_MAX_LENGTH + 1)))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe CONTENT_LENGTH_MESSAGE
                }
            }
        }

        context(name = "서로 다른 사진 fileId가 6개이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryRegisterRequest(request = createRegisterRequest(fileIds = createFileIds(count = MAX_COUNT + 1)))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe FILE_IDS_TOO_MANY_MESSAGE
                }
            }
        }

        context(name = "사진 fileId가 UUID 형식이 아니면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryRegisterRequest(request = createRegisterRequest(fileIds = listOf("../photo.png")))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe FILE_ID_INVALID_MESSAGE
                }
            }
        }
    }

    describe(name = "문의 식별자 검증") {
        context(name = "문의 식별자가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquirySeq(inquirySeq = 0L)
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe INQUIRY_SEQ_INVALID_MESSAGE
                }
            }
        }
    }

    describe(name = "문의 사진 업로드 주소 발급 요청 검증") {
        context(name = "사진이 5장이면") {
            it(name = "사진마다 Command를 반환한다.") {
                val commands = validator.validateInquiryPhotoUploadsRequest(request = createPhotoUploadsRequest(count = MAX_COUNT))

                commands.size shouldBe MAX_COUNT
            }
        }

        context(name = "사진이 6장이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryPhotoUploadsRequest(request = createPhotoUploadsRequest(count = MAX_COUNT + 1))
                }

                assertSoftly {
                    exception.codeAndMessage shouldBe BAD_REQUEST
                    exception.detailMessage shouldBe PHOTOS_SIZE_MESSAGE
                }
            }
        }

        context(name = "사진이 없으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryPhotoUploadsRequest(request = InquiryPhotoUploadsRequest(photos = emptyList()))
                }

                exception.detailMessage shouldBe PHOTOS_SIZE_MESSAGE
            }
        }

        context(name = "사진 형식이 GIF이면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryPhotoUploadsRequest(
                        request = createPhotoUploadsRequest(
                            count = 1,
                            contentType = "image/gif"
                        )
                    )
                }

                exception.detailMessage shouldBe PHOTO_CONTENT_TYPE_MESSAGE
            }
        }

        context(name = "사진 크기가 10MB를 넘으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validateInquiryPhotoUploadsRequest(
                        request = createPhotoUploadsRequest(
                            count = 1,
                            fileSize = MAX_FILE_SIZE + 1
                        )
                    )
                }

                exception.detailMessage shouldBe PHOTO_FILE_SIZE_MESSAGE
            }
        }
    }
})
