package com.thanksletter.modules.lock.common

import com.thanksletter.modules.lock.DistributedLock
import java.util.concurrent.TimeUnit.MILLISECONDS
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class DistributedLockTestService {

    @DistributedLock(
        name = "test",
        keys = ["key"]
    )
    fun <T> executeWithoutWait(
        key: String,
        task: () -> T
    ): T {
        return task()
    }

    @DistributedLock(
        name = "test",
        keys = ["key"],
        waitTime = 3
    )
    fun <T> executeWithWait(
        key: String,
        task: () -> T
    ): T {
        return task()
    }

    @DistributedLock(
        name = "test",
        keys = ["key"],
        leaseTime = 500,
        timeUnit = MILLISECONDS
    )
    fun <T> executeWithShortLease(
        key: String,
        task: () -> T
    ): T {
        return task()
    }

    @Transactional
    @DistributedLock(
        name = "test",
        keys = ["key"]
    )
    fun <T> executeInTransaction(
        key: String,
        task: () -> T
    ): T {
        return task()
    }

    @DistributedLock(
        name = "test",
        keys = ["key"],
        fallback = LockFallbackRecorder::class
    )
    fun <T> executeWithFallback(
        key: String,
        task: () -> T
    ): T {
        return task()
    }
}
