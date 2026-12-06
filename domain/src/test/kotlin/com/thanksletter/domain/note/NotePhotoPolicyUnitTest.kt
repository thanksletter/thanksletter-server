package com.thanksletter.domain.note

import com.thanksletter.domain.note.NotePhotoPolicy.MAX_FILE_SIZE
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class NotePhotoPolicyUnitTest : DescribeSpec(body = {
    describe(name = "쪽지 사진 형식 확인") {
        context(name = "WebP이면") {
            it(name = "허용한다.") {
                NotePhotoPolicy.isAllowedContentType(contentType = "image/webp") shouldBe true
            }
        }

        context(name = "HEIC이면") {
            it(name = "허용하지 않는다.") {
                NotePhotoPolicy.isAllowedContentType(contentType = "image/heic") shouldBe false
            }
        }
    }

    describe(name = "쪽지 사진 크기 확인") {
        context(name = "정확히 10MB이면") {
            it(name = "허용한다.") {
                NotePhotoPolicy.isAllowedFileSize(fileSize = MAX_FILE_SIZE) shouldBe true
            }
        }

        context(name = "10MB보다 1바이트 크면") {
            it(name = "허용하지 않는다.") {
                NotePhotoPolicy.isAllowedFileSize(fileSize = MAX_FILE_SIZE + 1) shouldBe false
            }
        }

        context(name = "0바이트이면") {
            it(name = "허용하지 않는다.") {
                NotePhotoPolicy.isAllowedFileSize(fileSize = 0) shouldBe false
            }
        }
    }

    describe(name = "쪽지 사진 객체 키 생성") {
        context(name = "PNG 파일이면") {
            it(name = "notes 폴더 아래 파일 ID와 png 확장자로 만든다.") {
                val objectKey = NotePhotoPolicy.createObjectKey(
                    fileId = "0193a1b2-0000-7000-8000-000000000000",
                    contentType = "image/png"
                )

                objectKey shouldBe "notes/0193a1b2-0000-7000-8000-000000000000.png"
            }
        }
    }
})
