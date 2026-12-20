package com.thanksletter.app.common.websocket

import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.springframework.scheduling.concurrent.CustomizableThreadFactory

class WebSocketExecutors(
    sendCoreThreadCount: Int,
    sendMaxThreadCount: Int,
    sendThreadNamePrefix: String,
    revalidationThreadNamePrefix: String
) {

    companion object {
        private const val SEND_THREAD_KEEP_ALIVE_SECONDS = 60L
    }

    val sendExecutor = ThreadPoolExecutor(
        sendCoreThreadCount,
        sendMaxThreadCount,
        SEND_THREAD_KEEP_ALIVE_SECONDS,
        TimeUnit.SECONDS,
        SynchronousQueue(),
        CustomizableThreadFactory(sendThreadNamePrefix)
    )

    private val revalidationExecutor = Executors.newSingleThreadExecutor(
        CustomizableThreadFactory(revalidationThreadNamePrefix)
    )

    private val revalidating = AtomicBoolean()

    fun revalidate(task: () -> Unit) {
        if (!revalidating.compareAndSet(false, true)) {
            return
        }
        try {
            revalidationExecutor.execute {
                try {
                    task()
                } finally {
                    revalidating.set(false)
                }
            }
        } catch (exception: RejectedExecutionException) {
            revalidating.set(false)
        }
    }

    fun shutdown() {
        sendExecutor.shutdownNow()
        revalidationExecutor.shutdownNow()
    }
}
