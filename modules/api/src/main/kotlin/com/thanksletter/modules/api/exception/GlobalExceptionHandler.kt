package com.thanksletter.modules.api.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.INTERNAL_SERVER_ERROR
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.METHOD_NOT_ALLOWED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NOT_FOUND
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.UNSUPPORTED_MEDIA_TYPE
import com.thanksletter.modules.api.log
import com.thanksletter.modules.api.log.RequestLogAttributes.recordError
import com.thanksletter.modules.api.response.ErrorResponse
import com.thanksletter.support.log.ExceptionSummary.summarize
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.NoHandlerFoundException
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class GlobalExceptionHandler {

    companion object {
        private const val MIN_SERVER_ERROR_CODE = 500
    }

    @ExceptionHandler(BusinessException::class)
    fun handleBusinessException(exception: BusinessException): ResponseEntity<ErrorResponse> {
        return toErrorResponse(
            codeAndMessage = exception.codeAndMessage,
            exception = exception
        )
    }

    @ExceptionHandler(
        MissingServletRequestParameterException::class,
        MethodArgumentTypeMismatchException::class,
        HttpMessageNotReadableException::class
    )
    fun handleInvalidRequestException(exception: Exception): ResponseEntity<ErrorResponse> {
        return toErrorResponse(
            codeAndMessage = BAD_REQUEST,
            exception = exception
        )
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotSupportedException(exception: HttpRequestMethodNotSupportedException): ResponseEntity<ErrorResponse> {
        val headers = HttpHeaders()
        exception.supportedHttpMethods?.let { headers.allow = it }
        return toErrorResponse(
            codeAndMessage = METHOD_NOT_ALLOWED,
            exception = exception,
            headers = headers
        )
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException::class)
    fun handleMediaTypeNotSupportedException(exception: HttpMediaTypeNotSupportedException): ResponseEntity<ErrorResponse> {
        return toErrorResponse(
            codeAndMessage = UNSUPPORTED_MEDIA_TYPE,
            exception = exception
        )
    }

    @ExceptionHandler(
        NoHandlerFoundException::class,
        NoResourceFoundException::class
    )
    fun handleNotFoundException(exception: Exception): ResponseEntity<ErrorResponse> {
        return toErrorResponse(
            codeAndMessage = NOT_FOUND,
            exception = exception
        )
    }

    @ExceptionHandler(Exception::class)
    fun handleServerException(exception: Exception): ResponseEntity<ErrorResponse> {
        return toErrorResponse(
            codeAndMessage = INTERNAL_SERVER_ERROR,
            exception = exception
        )
    }

    private fun toErrorResponse(
        codeAndMessage: CodeAndMessage,
        exception: Exception,
        headers: HttpHeaders = HttpHeaders()
    ): ResponseEntity<ErrorResponse> {
        recordError(
            codeAndMessage = codeAndMessage,
            exception = exception
        )
        logException(
            codeAndMessage = codeAndMessage,
            exception = exception
        )
        return ResponseEntity.status(codeAndMessage.code)
            .headers(headers)
            .body(ErrorResponse.from(codeAndMessage = codeAndMessage))
    }

    private fun logException(
        codeAndMessage: CodeAndMessage,
        exception: Exception
    ) {
        if (MIN_SERVER_ERROR_CODE <= codeAndMessage.code) {
            log.error(
                "요청을 처리하던 중 서버 오류가 발생했습니다. 오류 코드: {}, 원인: {}",
                codeAndMessage.name,
                summarize(exception = exception)
            )
            return
        }
        if (exception !is BusinessException || exception.detailMessage == null) {
            log.warn(
                "요청을 처리하지 못했습니다. 오류 코드: {}",
                codeAndMessage.name
            )
            return
        }
        log.warn(
            "요청을 처리하지 못했습니다. 오류 코드: {}, 원인: {}",
            codeAndMessage.name,
            exception.detailMessage
        )
    }
}
