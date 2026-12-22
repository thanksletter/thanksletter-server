package com.thanksletter.app.test.image.unittest

import com.thanksletter.app.core.image.facade.ImageRetentionFacade
import com.thanksletter.app.core.image.scheduler.ImageRetentionScheduler
import com.thanksletter.modules.lock.exception.LockTypeException
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk

class ImageRetentionSchedulerUnitTest : DescribeSpec({

    lateinit var imageRetentionFacade: ImageRetentionFacade
    lateinit var scheduler: ImageRetentionScheduler

    beforeEach {
        imageRetentionFacade = mockk()
        scheduler = ImageRetentionScheduler(imageRetentionFacade = imageRetentionFacade)
    }

    describe("사진 정리 예약 실행") {
        context("다른 서버가 이미 정리를 실행하고 있으면") {
            it("예외 없이 종료된다.") {
                every { imageRetentionFacade.deleteUnattachedImages(now = any()) } throws LockTypeException(
                    message = "같은 요청을 이미 처리하고 있습니다.",
                    cause = null
                )

                shouldNotThrowAny { scheduler.deleteUnattachedImages() }
            }
        }

        context("정리 중 다른 오류가 발생하면") {
            it("같은 예외가 발생한다.") {
                every { imageRetentionFacade.deleteUnattachedImages(now = any()) } throws IllegalStateException()

                shouldThrow<IllegalStateException> { scheduler.deleteUnattachedImages() }
            }
        }
    }
})
