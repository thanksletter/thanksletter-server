package com.thanksletter.support.log

object ExceptionSummary {
    private const val CAUSE_SEPARATOR = " <- "
    private const val MAX_CAUSE_DEPTH = 10
    private const val MAX_FRAME_COUNT = 20
    private const val MAX_STACK_TRACE_LENGTH = 4_000
    private const val LINE_SEPARATOR = "\n"
    private const val FRAME_PREFIX = "\tat "

    fun summarize(exception: Throwable): String {
        val causeTypes = generateSequence(exception) { it.cause }
            .take(MAX_CAUSE_DEPTH)
            .joinToString(CAUSE_SEPARATOR) { it.javaClass.name }
        val origin = exception.stackTrace.firstOrNull() ?: return causeTypes
        return "$causeTypes at ${origin.className}.${origin.methodName}:${origin.lineNumber}"
    }

    fun describeStackTrace(exception: Throwable): String {
        return generateSequence(exception) { it.cause }
            .take(MAX_CAUSE_DEPTH)
            .toList()
            .reversed()
            .joinToString(LINE_SEPARATOR) { describeFrames(exception = it) }
            .take(MAX_STACK_TRACE_LENGTH)
    }

    private fun describeFrames(exception: Throwable): String {
        val frames = exception.stackTrace
            .take(MAX_FRAME_COUNT)
            .map { "$FRAME_PREFIX$it" }
        return (listOf(exception.javaClass.name) + frames).joinToString(LINE_SEPARATOR)
    }
}
