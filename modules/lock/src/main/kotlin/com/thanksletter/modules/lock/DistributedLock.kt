package com.thanksletter.modules.lock

import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeUnit.SECONDS

@Target(AnnotationTarget.FUNCTION)
@Retention(value = AnnotationRetention.RUNTIME)
@JvmRepeatable(value = DistributedLocks::class)
annotation class DistributedLock(
    val name: String,
    val keys: Array<String>,
    val waitTime: Long = 0,
    val leaseTime: Long = 5,
    val timeUnit: TimeUnit = SECONDS
)
