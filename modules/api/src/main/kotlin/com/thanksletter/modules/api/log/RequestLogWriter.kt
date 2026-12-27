package com.thanksletter.modules.api.log

import com.fasterxml.jackson.databind.util.RawValue
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage
import com.thanksletter.modules.api.log.RequestLogAttributes.CODE_AND_MESSAGE_ATTRIBUTE
import com.thanksletter.modules.api.log.RequestLogAttributes.EXCEPTION_ATTRIBUTE
import com.thanksletter.modules.api.log.RequestLogAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.modules.api.requestLog
import com.thanksletter.support.log.ExceptionSummary
import com.thanksletter.support.log.LogField
import com.thanksletter.support.log.LogField.CLIENT
import com.thanksletter.support.log.LogField.CLIENT_AGENT
import com.thanksletter.support.log.LogField.CLIENT_IP
import com.thanksletter.support.log.LogField.CLIENT_REFERER
import com.thanksletter.support.log.LogField.DURATION_MS
import com.thanksletter.support.log.LogField.ERROR
import com.thanksletter.support.log.LogField.ERROR_CODE
import com.thanksletter.support.log.LogField.ERROR_MESSAGE
import com.thanksletter.support.log.LogField.ERROR_STACK_TRACE
import com.thanksletter.support.log.LogField.REQUEST
import com.thanksletter.support.log.LogField.REQUEST_BODY
import com.thanksletter.support.log.LogField.REQUEST_METHOD
import com.thanksletter.support.log.LogField.REQUEST_PARAMS
import com.thanksletter.support.log.LogField.REQUEST_PATH
import com.thanksletter.support.log.LogField.REQUEST_URI
import com.thanksletter.support.log.LogField.STATUS
import com.thanksletter.support.log.LogField.USER
import com.thanksletter.support.log.LogField.USER_SEQ
import com.thanksletter.support.log.LogMasker
import jakarta.servlet.http.HttpServletRequest
import org.slf4j.event.Level
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED_VALUE
import org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE
import org.springframework.web.servlet.HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE
import org.springframework.web.util.ContentCachingRequestWrapper

object RequestLogWriter {

    private const val FORWARDED_FOR_HEADER = "X-Forwarded-For"
    private const val FORWARDED_FOR_SEPARATOR = ","
    private const val PATH_SEPARATOR = "/"
    private const val MIN_CLIENT_ERROR_CODE = 400
    private const val MIN_SERVER_ERROR_CODE = 500
    private const val MAX_TEXT_LENGTH = 500
    private const val UNMATCHED_PATH = "/**"
    private const val MASK = "***"
    private const val API_PATH_PREFIX = "/api/"
    private val BODY_PARAMETER_CONTENT_TYPES = listOf(APPLICATION_FORM_URLENCODED_VALUE, "multipart/")
    private val ORIGIN_PATTERN = Regex(pattern = "(?i)^https?://([a-z0-9._-]+|\\[[0-9a-f:.]+])(:[0-9]{1,5})?(?=[/?#]|$)")
    private val EMPTY_PATH_SEGMENT = Regex(pattern = "^$")
    private val PLAIN_PATH_SEGMENT = Regex(pattern = "^([a-z._-]*|[0-9]+)$")

    fun write(
        request: ContentCachingRequestWrapper,
        status: Int,
        durationMs: Long,
        unhandledException: Throwable?
    ) {
        val codeAndMessage = findCodeAndMessage(
            request = request,
            unhandledException = unhandledException
        )
        val exception = unhandledException ?: request.getAttribute(EXCEPTION_ATTRIBUTE) as? Throwable
        val resultCode = maxOf(status, codeAndMessage?.code ?: status)
        val path = request.getAttribute(BEST_MATCHING_PATTERN_ATTRIBUTE)?.toString()
        val requestFields = createRequestFields(
            request = request,
            path = path
        )
        val errorFields = createErrorFields(
            codeAndMessage = codeAndMessage,
            exception = exception,
            status = status
        )
        val userFields = mapOf(USER_SEQ to request.getAttribute(USER_SEQ_ATTRIBUTE))
        val clientFields = createClientFields(request = request)
        val fields = mapOf(
            STATUS to status,
            DURATION_MS to durationMs,
            REQUEST to removeEmptyFields(fields = requestFields),
            USER to removeEmptyFields(fields = userFields),
            CLIENT to removeEmptyFields(fields = clientFields),
            ERROR to removeEmptyFields(fields = errorFields)
        )
        val event = removeEmptyFields(fields = fields).entries
            .fold(requestLog.atLevel(findLevel(resultCode = resultCode))) { event, (name, value) -> event.addKeyValue(name, value) }
        event.log("${request.method} ${path ?: requestFields[REQUEST_URI]}")
    }

    private fun removeEmptyFields(fields: Map<LogField, Any?>): Map<String, Any?> {
        return fields.filterValues { it != null && it != emptyMap<String, Any?>() }
            .mapKeys { (field, _) -> field.fieldName }
    }

    private fun findCodeAndMessage(
        request: HttpServletRequest,
        unhandledException: Throwable?
    ): CodeAndMessage? {
        if (unhandledException != null) {
            return CommonCodeAndMessage.INTERNAL_SERVER_ERROR
        }
        return request.getAttribute(CODE_AND_MESSAGE_ATTRIBUTE) as? CodeAndMessage
    }

    private fun createRequestFields(
        request: ContentCachingRequestWrapper,
        path: String?
    ): Map<LogField, Any?> {
        val uri = createMaskedUri(
            request = request,
            path = path
        )
        val maskedBody = LogMasker.maskJson(json = request.contentAsByteArray)
        return mapOf(
            REQUEST_METHOD to request.method,
            REQUEST_PATH to path,
            REQUEST_URI to uri.takeIf { it != path },
            REQUEST_PARAMS to createMaskedParams(request = request),
            REQUEST_BODY to maskedBody?.let { RawValue(it) }
        )
    }

    private fun createClientFields(request: HttpServletRequest): Map<LogField, Any?> {
        return mapOf(
            CLIENT_IP to findClientIp(request = request),
            CLIENT_AGENT to request.getHeader(HttpHeaders.USER_AGENT)?.take(n = MAX_TEXT_LENGTH),
            CLIENT_REFERER to findRefererOrigin(request = request)
        )
    }

    private fun createMaskedUri(
        request: HttpServletRequest,
        path: String?
    ): String {
        if (path == null || path == UNMATCHED_PATH) {
            return createUnmatchedUri(request = request)
        }
        val variables = request.getAttribute(URI_TEMPLATE_VARIABLES_ATTRIBUTE) as? Map<*, *> ?: return path
        return variables.entries.fold(path) { uri, (name, value) ->
            val maskedValue = LogMasker.maskValue(
                name = name.toString(),
                value = value.toString()
            )
            uri.replace("{$name}", maskedValue)
        }.take(n = MAX_TEXT_LENGTH)
    }

    private fun createUnmatchedUri(request: HttpServletRequest): String {
        val uri = request.requestURI
        val plainSegment = if (uri.startsWith(API_PATH_PREFIX)) PLAIN_PATH_SEGMENT else EMPTY_PATH_SEGMENT
        return uri.split(PATH_SEPARATOR)
            .joinToString(separator = PATH_SEPARATOR) { if (plainSegment.matches(it)) it else MASK }
            .take(n = MAX_TEXT_LENGTH)
    }

    private fun createMaskedParams(request: HttpServletRequest): Map<String, Any?> {
        if (BODY_PARAMETER_CONTENT_TYPES.any { request.contentType.orEmpty().startsWith(prefix = it, ignoreCase = true) }) {
            return emptyMap()
        }
        return request.parameterMap.mapValues { (name, values) ->
            val maskedValues = values.map {
                LogMasker.maskValue(
                    name = name,
                    value = it
                ).take(n = MAX_TEXT_LENGTH)
            }
            maskedValues.singleOrNull() ?: maskedValues
        }
    }

    private fun findClientIp(request: HttpServletRequest): String {
        val forwardedFor = request.getHeader(FORWARDED_FOR_HEADER) ?: return request.remoteAddr
        return forwardedFor.substringBefore(delimiter = FORWARDED_FOR_SEPARATOR)
            .trim()
            .take(n = MAX_TEXT_LENGTH)
    }

    private fun findRefererOrigin(request: HttpServletRequest): String? {
        val referer = request.getHeader(HttpHeaders.REFERER) ?: return null
        return ORIGIN_PATTERN.find(input = referer)?.value?.take(n = MAX_TEXT_LENGTH)
    }

    private fun createErrorFields(
        codeAndMessage: CodeAndMessage?,
        exception: Throwable?,
        status: Int
    ): Map<LogField, Any?> {
        if (codeAndMessage == null) {
            return createStatusErrorFields(status = status)
        }
        val serverError = exception.takeIf { MIN_SERVER_ERROR_CODE <= codeAndMessage.code }
        val errorMessage = serverError?.let { ExceptionSummary.summarize(exception = it) } ?: codeAndMessage.message
        return mapOf(
            ERROR_CODE to codeAndMessage.name,
            ERROR_MESSAGE to errorMessage.take(n = MAX_TEXT_LENGTH),
            ERROR_STACK_TRACE to serverError?.let { ExceptionSummary.describeStackTrace(exception = it) }
        )
    }

    private fun createStatusErrorFields(status: Int): Map<LogField, Any?> {
        val httpStatus = HttpStatus.values().find { it.value() == status && it.isError } ?: return emptyMap()
        val commonCodeAndMessage = CommonCodeAndMessage.entries.find { it.code == status }
        return mapOf(
            ERROR_CODE to httpStatus.name,
            ERROR_MESSAGE to (commonCodeAndMessage?.message ?: httpStatus.reasonPhrase)
        )
    }

    private fun findLevel(resultCode: Int): Level {
        if (MIN_SERVER_ERROR_CODE <= resultCode) {
            return Level.ERROR
        }
        if (MIN_CLIENT_ERROR_CODE <= resultCode) {
            return Level.WARN
        }
        return Level.INFO
    }
}
