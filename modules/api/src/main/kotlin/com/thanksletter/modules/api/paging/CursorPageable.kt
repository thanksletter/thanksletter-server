package com.thanksletter.modules.api.paging

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.VALUE_PARAMETER)
annotation class CursorPageable(
    val limit: Int = 20,
    val maxLimit: Int = 50
)
