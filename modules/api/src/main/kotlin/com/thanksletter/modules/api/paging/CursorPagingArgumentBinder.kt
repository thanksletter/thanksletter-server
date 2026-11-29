package com.thanksletter.modules.api.paging

import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import org.springframework.core.MethodParameter
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer

class CursorPagingArgumentBinder : HandlerMethodArgumentResolver {

    companion object {
        private const val INDEX = "index"
        private const val LIMIT = "limit"
    }

    override fun supportsParameter(parameter: MethodParameter): Boolean {
        return parameter.hasParameterAnnotation(CursorPageable::class.java)
                && parameter.parameterType == Cursor::class.java
    }

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?
    ): Cursor {
        val cursorPageable = parameter.getParameterAnnotation(CursorPageable::class.java)!!
        val index = parseIndex(index = webRequest.getParameter(INDEX))
        val limit = parseLimit(
            limit = webRequest.getParameter(LIMIT),
            defaultLimit = cursorPageable.limit,
            maxLimit = cursorPageable.maxLimit
        )
        return Cursor(
            index = index,
            limit = limit
        )
    }

    private fun parseIndex(index: String?): Long? {
        if (index.isNullOrBlank()) {
            return null
        }
        val parsedIndex = index.toLongOrNull()
        if (parsedIndex == null || parsedIndex <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "다음 페이지 정보가 올바르지 않습니다."
            )
        }
        return parsedIndex
    }

    private fun parseLimit(
        limit: String?,
        defaultLimit: Int,
        maxLimit: Int
    ): Int {
        if (limit.isNullOrBlank()) {
            return defaultLimit
        }
        val parsedLimit = limit.toIntOrNull()
        if (parsedLimit == null || parsedLimit < 1 || maxLimit < parsedLimit) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "한 번에 조회할 수 있는 개수는 1개에서 ${maxLimit}개입니다."
            )
        }
        return parsedLimit
    }
}
