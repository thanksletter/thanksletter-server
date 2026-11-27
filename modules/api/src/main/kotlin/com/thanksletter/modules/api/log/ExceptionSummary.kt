package com.thanksletter.modules.api.log

object ExceptionSummary {
    private const val CAUSE_SEPARATOR = " <- "
    private const val MAX_CAUSE_DEPTH = 10

    fun summarize(exception: Throwable): String {
        val causeTypes = generateSequence(exception) { it.cause }
            .take(MAX_CAUSE_DEPTH)
            .joinToString(CAUSE_SEPARATOR) { it.javaClass.name }
        val origin = exception.stackTrace.firstOrNull() ?: return causeTypes
        return "$causeTypes at ${origin.className}.${origin.methodName}:${origin.lineNumber}"
    }
}
