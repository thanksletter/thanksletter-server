package com.thanksletter.modules.log

import java.util.concurrent.atomic.AtomicLong

internal class LostLogReporter(
    private val intervalMs: Long
) {
    private val lostCount = AtomicLong()
    private val lastReportedAt = AtomicLong()

    fun report(
        cause: Exception,
        now: Long
    ) {
        lostCount.incrementAndGet()
        val reportedAt = lastReportedAt.get()
        if (now - reportedAt >= intervalMs && lastReportedAt.compareAndSet(reportedAt, now)) {
            log.warn("로그를 수집 서버로 전송하지 못했습니다. 건수: {}, 원인: {}", lostCount.getAndSet(0), cause.javaClass.simpleName)
        }
    }
}
