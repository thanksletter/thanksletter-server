package com.thanksletter.modules.lock

@Target(AnnotationTarget.FUNCTION)
@Retention(value = AnnotationRetention.RUNTIME)
annotation class DistributedLocks(val value: Array<DistributedLock>)
