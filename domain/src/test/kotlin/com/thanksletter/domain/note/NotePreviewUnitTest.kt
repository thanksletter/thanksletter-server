package com.thanksletter.domain.note

import com.thanksletter.domain.note.NotePreview.CONTENT_HEAD_MAX_LENGTH
import com.thanksletter.domain.note.NotePreview.MAX_LENGTH
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class NotePreviewUnitTest : DescribeSpec(body = {
    val textBeforeLastLetter = "가".repeat(n = MAX_LENGTH - 1)

    describe(name = "쪽지 미리 보기 생성") {
        context(name = "본문이 40자이면") {
            it(name = "본문 전체를 미리 보기로 만든다.") {
                val content = "가".repeat(n = MAX_LENGTH)

                val preview = NotePreview.truncate(contentHead = content)

                preview shouldBe content
            }
        }

        context(name = "본문이 이모지 41개이면") {
            it(name = "앞의 이모지 40개를 미리 보기로 만든다.") {
                val content = "😀".repeat(n = MAX_LENGTH + 1)

                val preview = NotePreview.truncate(contentHead = content)

                preview shouldBe "😀".repeat(n = MAX_LENGTH)
            }
        }

        context(name = "40번째 글자가 가족 이모지 👨‍👩‍👧이고 뒤에 글자가 더 있으면") {
            it(name = "가족 이모지를 나누지 않고 40번째 글자로 포함한다.") {
                val content = "${textBeforeLastLetter}👨‍👩‍👧나"

                val preview = NotePreview.truncate(contentHead = content)

                preview shouldBe "${textBeforeLastLetter}👨‍👩‍👧"
            }
        }

        context(name = "40번째 글자가 국기 이모지 🇰🇷이고 뒤에 글자가 더 있으면") {
            it(name = "국기 이모지를 나누지 않고 40번째 글자로 포함한다.") {
                val content = "${textBeforeLastLetter}🇰🇷나"

                val preview = NotePreview.truncate(contentHead = content)

                preview shouldBe "${textBeforeLastLetter}🇰🇷"
            }
        }

        context(name = "40번째 글자가 피부색을 바꾼 이모지 👍🏽이고 뒤에 글자가 더 있으면") {
            it(name = "피부색을 바꾼 이모지를 나누지 않고 40번째 글자로 포함한다.") {
                val content = "${textBeforeLastLetter}👍🏽나"

                val preview = NotePreview.truncate(contentHead = content)

                preview shouldBe "${textBeforeLastLetter}👍🏽"
            }
        }

        context(name = "본문 앞부분이 200자에서 잘려 마지막 가족 이모지 👨‍👩‍👧‍👦가 일부만 있으면") {
            it(name = "일부만 있는 가족 이모지를 빼고 미리 보기를 만든다.") {
                val family = "👨‍👩‍👧‍👦"
                val content = family.repeat(n = 30)
                val contentHead = content.substring(
                    startIndex = 0,
                    endIndex = content.offsetByCodePoints(0, CONTENT_HEAD_MAX_LENGTH)
                )

                val preview = NotePreview.truncate(contentHead = contentHead)

                preview shouldBe family.repeat(n = 28)
            }
        }
    }
})
