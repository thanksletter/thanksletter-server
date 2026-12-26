package com.thanksletter.modules.api.log

import com.thanksletter.modules.api.log
import com.thanksletter.support.log.LogField.REQUEST_ID
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.util.UUID
import java.util.concurrent.TimeUnit.NANOSECONDS
import org.slf4j.MDC
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR
import org.springframework.stereotype.Component
import org.springframework.web.cors.CorsUtils
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.util.ContentCachingRequestWrapper

@Component
@Order(value = Ordered.HIGHEST_PRECEDENCE)
class RequestLogFilter : OncePerRequestFilter() {

    companion object {
        private const val HEALTH_CHECK_PATH = "/api/health"
        private const val MAX_REQUEST_BODY_BYTES = 10_240
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        if (isLogTarget(request = request)) {
            doFilterWithRequestLog(
                request = request,
                response = response,
                filterChain = filterChain
            )
            return
        }
        filterChain.doFilter(request, response)
    }

    private fun isLogTarget(request: HttpServletRequest): Boolean {
        return request.requestURI != HEALTH_CHECK_PATH
                && !CorsUtils.isPreFlightRequest(request)
    }

    private fun doFilterWithRequestLog(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val cachedRequest = ContentCachingRequestWrapper(
            request,
            MAX_REQUEST_BODY_BYTES
        )
        val startedAt = System.nanoTime()
        var unhandledException: Throwable? = null
        MDC.put(REQUEST_ID.fieldName, UUID.randomUUID().toString())
        try {
            filterChain.doFilter(cachedRequest, response)
        } catch (exception: Throwable) {
            unhandledException = exception
            throw exception
        } finally {
            writeRequestLog(
                request = cachedRequest,
                status = if (unhandledException == null) response.status else INTERNAL_SERVER_ERROR.value(),
                durationMs = NANOSECONDS.toMillis(System.nanoTime() - startedAt),
                unhandledException = unhandledException
            )
            MDC.remove(REQUEST_ID.fieldName)
        }
    }

    private fun writeRequestLog(
        request: ContentCachingRequestWrapper,
        status: Int,
        durationMs: Long,
        unhandledException: Throwable?
    ) {
        try {
            RequestLogWriter.write(
                request = request,
                status = status,
                durationMs = durationMs,
                unhandledException = unhandledException
            )
        } catch (exception: Exception) {
            log.warn("요청 로그를 기록하지 못했습니다.", exception)
        }
    }
}
