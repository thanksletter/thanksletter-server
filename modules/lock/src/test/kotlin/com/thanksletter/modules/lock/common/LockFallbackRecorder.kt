package com.thanksletter.modules.lock.common

import com.thanksletter.modules.lock.LockFallback
import org.springframework.stereotype.Component

@Component
class LockFallbackRecorder : LockFallback {

    val executedKeyValues = mutableListOf<List<Any>>()

    override fun execute(
        keyValues: List<Any>,
        task: () -> Any?
    ): Any? {
        executedKeyValues.add(keyValues)
        return task()
    }
}
