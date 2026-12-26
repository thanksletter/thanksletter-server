package com.thanksletter.modules.api.retry

object RetryExecutor {

    private val RETRY_DELAY_MILLIS = 100L..300L

    fun <T> executeWithRetry(
        isRetryable: (RuntimeException) -> Boolean,
        request: () -> T
    ): T {
        try {
            return request()
        } catch (ex: RuntimeException) {
            if (!isRetryable(ex)) {
                throw ex
            }
        }
        Thread.sleep(RETRY_DELAY_MILLIS.random())
        return request()
    }
}
