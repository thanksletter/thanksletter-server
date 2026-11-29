package com.thanksletter.modules.lock.common

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit.SECONDS

object ConcurrencyExecutor {

    private const val TIMEOUT_SECONDS = 10L
    private val TIMEOUT_EXCEPTION = IllegalStateException("동시 실행이 제한 시간 안에 완료되지 않았습니다.")

    fun <T> run(tasks: List<() -> T>): List<Result<T>> {
        val executor = Executors.newFixedThreadPool(tasks.size)
        val ready = CountDownLatch(tasks.size)
        val start = CountDownLatch(1)
        val done = CountDownLatch(tasks.size)
        val results = ConcurrentHashMap<Int, Result<T>>()
        tasks.forEachIndexed { index, task ->
            executor.submit {
                try {
                    ready.countDown()
                    start.await()
                    results[index] = runCatching { task() }
                } finally {
                    done.countDown()
                }
            }
        }
        ready.await(
            TIMEOUT_SECONDS,
            SECONDS
        )
        start.countDown()
        done.await(
            TIMEOUT_SECONDS,
            SECONDS
        )
        executor.shutdownNow()
        val taskResults = tasks.indices.map { results[it] ?: Result.failure(exception = TIMEOUT_EXCEPTION) }
        return taskResults
    }
}
