package com.thanksletter.modules.lock

import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.reflect.KClass

@Target(AnnotationTarget.FUNCTION)
@Retention(value = AnnotationRetention.RUNTIME)
annotation class DistributedLock(
    val name: String,
    val keys: Array<String> = [],
    val sorted: Boolean = false,
    val fixedKey: String = "",
    val waitTime: Long = 0,
    val leaseTime: Long = 5,
    val timeUnit: TimeUnit = SECONDS,
    val fallback: KClass<out LockFallback> = LockFallback::class
)
