package com.thanksletter.modules.lock

import com.thanksletter.modules.api.log.ExceptionSummary.summarize
import com.thanksletter.modules.lock.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.memory.core.lock.LockCommandRepository
import java.time.Duration
import java.util.UUID
import org.springframework.dao.DataAccessException
import org.springframework.stereotype.Component

@Component
class LockExecutor(
    private val lockCommandRepository: LockCommandRepository
) {

    companion object {
        private val LOCK_EXPIRATION: Duration = Duration.ofSeconds(5)
        private val LOCK_WAIT: Duration = Duration.ofSeconds(3)
        private val LOCK_RETRY_INTERVAL: Duration = Duration.ofMillis(50)
    }

    fun <T> executeWithLock(
        key: String,
        task: () -> T
    ): T {
        val lockToken = acquire(key = key)
        try {
            return task()
        } finally {
            release(
                key = key,
                lockToken = lockToken
            )
        }
    }

    fun <T> executeWithLockWithoutWait(
        key: String,
        task: () -> T
    ): T {
        val lockToken = UUID.randomUUID().toString()
        if (!tryAcquire(key = key, lockToken = lockToken)) {
            throw LockTypeException.of(
                codeAndMessage = REQUEST_IN_PROGRESS,
                detailMessage = "같은 요청을 이미 처리하고 있습니다.",
                cause = null
            )
        }
        try {
            return task()
        } finally {
            release(
                key = key,
                lockToken = lockToken
            )
        }
    }

    private fun acquire(key: String): String {
        val lockToken = UUID.randomUUID().toString()
        val deadline = System.nanoTime() + LOCK_WAIT.toNanos()
        while (!tryAcquire(key = key, lockToken = lockToken)) {
            if (deadline <= System.nanoTime()) {
                throw LockTypeException.of(
                    codeAndMessage = REQUEST_IN_PROGRESS,
                    detailMessage = "같은 요청의 처리 대기 시간이 초과되었습니다.",
                    cause = null
                )
            }
            Thread.sleep(LOCK_RETRY_INTERVAL.toMillis())
        }
        return lockToken
    }

    private fun tryAcquire(
        key: String,
        lockToken: String
    ): Boolean {
        val acquired = lockCommandRepository.acquire(
            key = key,
            lockToken = lockToken,
            expiration = LOCK_EXPIRATION
        )
        return acquired
    }

    private fun release(
        key: String,
        lockToken: String
    ) {
        try {
            lockCommandRepository.releaseByKeyAndLockToken(
                key = key,
                lockToken = lockToken
            )
        } catch (ex: DataAccessException) {
            log.warn(
                "중복 요청 방지 상태를 해제하지 못했습니다. 원인: {}",
                summarize(exception = ex)
            )
        }
    }
}
