package com.thanksletter.modules.lock

import com.thanksletter.storage.memory.core.lock.LockCommandRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import java.time.Duration

class LockExecutorUnitTest : DescribeSpec(body = {
    val key = "note-retention"
    val expiration = Duration.ofMinutes(30)

    describe(name = "락을 획득했을 때만 작업 실행") {
        context(name = "다른 서버가 이미 락을 획득했으면") {
            it(name = "작업을 실행하지 않고 false를 반환한다.") {
                val lockCommandRepository = mockk<LockCommandRepository>()
                every { lockCommandRepository.acquire(key = key, lockToken = any(), expiration = expiration) } returns false
                val lockExecutor = LockExecutor(lockCommandRepository = lockCommandRepository)
                var executed = false

                val acquired = lockExecutor.executeIfLockAcquired(
                    key = key,
                    expiration = expiration
                ) { executed = true }

                acquired shouldBe false
                executed shouldBe false
            }
        }

        context(name = "락을 획득하면") {
            it(name = "작업을 실행하고 같은 토큰으로 락을 해제한다.") {
                val lockCommandRepository = mockk<LockCommandRepository>()
                every { lockCommandRepository.acquire(key = key, lockToken = any(), expiration = expiration) } returns true
                justRun { lockCommandRepository.releaseByKeyAndLockToken(key = key, lockToken = any()) }
                val lockExecutor = LockExecutor(lockCommandRepository = lockCommandRepository)
                var executed = false

                val acquired = lockExecutor.executeIfLockAcquired(
                    key = key,
                    expiration = expiration
                ) { executed = true }

                acquired shouldBe true
                executed shouldBe true
                verify(exactly = 1) { lockCommandRepository.releaseByKeyAndLockToken(key = key, lockToken = any()) }
            }
        }
    }
})
