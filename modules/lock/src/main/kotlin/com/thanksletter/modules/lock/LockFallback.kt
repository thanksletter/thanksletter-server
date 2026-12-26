package com.thanksletter.modules.lock

interface LockFallback {
    fun execute(
        keyValues: List<Any>,
        task: () -> Any?
    ): Any?
}
