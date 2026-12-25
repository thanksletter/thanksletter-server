package com.thanksletter.domain.rollingpaper

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.time.Instant

class RollingPaperPostItUnitTest : DescribeSpec(body = {
    val rollingPaperUserSeq = 1L
    val authorUserSeq = 2L
    val otherUserSeq = 3L
    val deletedAt = Instant.parse("2026-11-23T12:00:00Z")
    val thirtySeconds = Duration.ofSeconds(30)
    val rollingPaper = RollingPaper(
        seq = 10L,
        userSeq = rollingPaperUserSeq,
        group = false
    )
    val groupRollingPaper = RollingPaper(
        seq = 11L,
        userSeq = rollingPaperUserSeq,
        group = true
    )

    fun createPostIt(
        authorUserSeq: Long?,
        deletedAt: Instant?
    ): RollingPaperPostIt {
        return RollingPaperPostIt(
            seq = 100L,
            rollingPaperSeq = rollingPaper.seq,
            authorUserSeq = authorUserSeq,
            deleted = deletedAt != null,
            deletedAt = deletedAt,
            deleterUserSeq = deletedAt?.let { rollingPaperUserSeq }
        )
    }

    describe(name = "포스트잇 삭제 권한 확인") {
        context(name = "포스트잇 작성자면") {
            it(name = "삭제할 수 있다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val deletable = postIt.isDeletableBy(
                    userSeq = authorUserSeq,
                    rollingPaper = rollingPaper
                )

                deletable shouldBe true
            }
        }

        context(name = "롤링 페이퍼 주인이면") {
            it(name = "다른 사람의 포스트잇도 삭제할 수 있다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val deletable = postIt.isDeletableBy(
                    userSeq = rollingPaperUserSeq,
                    rollingPaper = rollingPaper
                )

                deletable shouldBe true
            }
        }

        context(name = "작성자도 롤링 페이퍼 주인도 아니면") {
            it(name = "삭제할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val deletable = postIt.isDeletableBy(
                    userSeq = otherUserSeq,
                    rollingPaper = rollingPaper
                )

                deletable shouldBe false
            }
        }

        context(name = "익명 포스트잇이면") {
            it(name = "롤링 페이퍼 주인이 아닌 로그인 사용자는 삭제할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = null,
                    deletedAt = null
                )

                val deletable = postIt.isDeletableBy(
                    userSeq = otherUserSeq,
                    rollingPaper = rollingPaper
                )

                deletable shouldBe false
            }
        }
    }

    describe(name = "포스트잇을 삭제한 사용자 확인") {
        context(name = "포스트잇을 삭제한 사용자면") {
            it(name = "삭제한 사용자로 판단한다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = deletedAt
                )

                val deleter = postIt.isDeletedBy(userSeq = rollingPaperUserSeq)

                deleter shouldBe true
            }
        }

        context(name = "작성자여도 포스트잇을 삭제하지 않았으면") {
            it(name = "삭제한 사용자로 판단하지 않는다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = deletedAt
                )

                val deleter = postIt.isDeletedBy(userSeq = authorUserSeq)

                deleter shouldBe false
            }
        }
    }

    describe(name = "포스트잇 복구 시간 확인") {
        context(name = "삭제한 지 30초가 되는 시각이면") {
            it(name = "복구할 수 있다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = deletedAt
                )

                val restorable = postIt.isRestorableAt(restoredAt = deletedAt.plus(thirtySeconds))

                restorable shouldBe true
            }
        }

        context(name = "삭제한 지 30초가 지났으면") {
            it(name = "복구할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = deletedAt
                )

                val restorable = postIt.isRestorableAt(restoredAt = deletedAt.plus(thirtySeconds).plusMillis(1))

                restorable shouldBe false
            }
        }

        context(name = "삭제 시각이 없으면") {
            it(name = "복구할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val restorable = postIt.isRestorableAt(restoredAt = deletedAt)

                restorable shouldBe false
            }
        }
    }

    describe(name = "포스트잇 수정 권한 확인") {
        context(name = "포스트잇 작성자면") {
            it(name = "수정할 수 있다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val editable = postIt.isEditableBy(userSeq = authorUserSeq)

                editable shouldBe true
            }
        }

        context(name = "롤링 페이퍼 주인이어도 작성자가 아니면") {
            it(name = "수정할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val editable = postIt.isEditableBy(userSeq = rollingPaperUserSeq)

                editable shouldBe false
            }
        }

        context(name = "작성자가 없는 포스트잇이면") {
            it(name = "수정할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = null,
                    deletedAt = null
                )

                val editable = postIt.isEditableBy(userSeq = otherUserSeq)

                editable shouldBe false
            }
        }
    }

    describe(name = "포스트잇 배치 변경 권한 확인") {
        context(name = "포스트잇 작성자면") {
            it(name = "배치를 변경할 수 있다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val movable = postIt.isMovableBy(
                    userSeq = authorUserSeq,
                    rollingPaper = groupRollingPaper
                )

                movable shouldBe true
            }
        }

        context(name = "나에게 받기 주인이면") {
            it(name = "다른 사람의 포스트잇 배치를 변경할 수 있다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val movable = postIt.isMovableBy(
                    userSeq = rollingPaperUserSeq,
                    rollingPaper = rollingPaper
                )

                movable shouldBe true
            }
        }

        context(name = "함께 쓰기 주인이어도 작성자가 아니면") {
            it(name = "배치를 변경할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val movable = postIt.isMovableBy(
                    userSeq = rollingPaperUserSeq,
                    rollingPaper = groupRollingPaper
                )

                movable shouldBe false
            }
        }

        context(name = "작성자도 나에게 받기 주인도 아니면") {
            it(name = "배치를 변경할 수 없다.") {
                val postIt = createPostIt(
                    authorUserSeq = authorUserSeq,
                    deletedAt = null
                )

                val movable = postIt.isMovableBy(
                    userSeq = otherUserSeq,
                    rollingPaper = rollingPaper
                )

                movable shouldBe false
            }
        }
    }
})
