package com.thanksletter.admin.common.exception

import com.thanksletter.admin.common.exception.LockCodeAndMessage.REQUEST_IN_PROGRESS
import com.thanksletter.admin.log
import com.thanksletter.modules.api.response.ErrorResponse
import com.thanksletter.modules.lock.exception.LockTypeException
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
@Order(value = Ordered.HIGHEST_PRECEDENCE)
class LockExceptionHandler {

    @ExceptionHandler(LockTypeException::class)
    fun handleLockTypeException(exception: LockTypeException): ResponseEntity<ErrorResponse> {
        log.warn(
            "요청을 처리하지 못했습니다. 오류 코드: {}, 원인: {}",
            REQUEST_IN_PROGRESS.name,
            exception.message
        )
        val errorResponse = ResponseEntity.status(REQUEST_IN_PROGRESS.code)
            .body(ErrorResponse.from(codeAndMessage = REQUEST_IN_PROGRESS))
        return errorResponse
    }
}
