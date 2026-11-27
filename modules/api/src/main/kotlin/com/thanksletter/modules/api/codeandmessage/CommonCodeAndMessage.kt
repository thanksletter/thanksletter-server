package com.thanksletter.modules.api.codeandmessage

enum class CommonCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    OK(
        code = 200,
        message = "요청을 처리했습니다."
    ),
    CREATED(
        code = 201,
        message = "요청을 처리했습니다."
    ),
    NO_CONTENT(
        code = 204,
        message = "요청을 처리했습니다."
    ),
    INVALID_REQUEST(
        code = 400,
        message = "요청 값이 올바르지 않습니다."
    ),
    FORBIDDEN(
        code = 403,
        message = "요청을 처리할 권한이 없습니다."
    ),
    NOT_FOUND(
        code = 404,
        message = "요청한 주소를 찾을 수 없습니다."
    ),
    METHOD_NOT_ALLOWED(
        code = 405,
        message = "허용되지 않은 요청 방식입니다."
    ),
    UNSUPPORTED_MEDIA_TYPE(
        code = 415,
        message = "지원하지 않는 요청 형식입니다."
    ),
    INTERNAL_SERVER_ERROR(
        code = 500,
        message = "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."
    )
}
