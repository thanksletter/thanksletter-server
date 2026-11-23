package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class RollingPaperCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    POST_IT_DELETE_FORBIDDEN(
        code = 403,
        message = "포스트잇을 삭제할 권한이 없습니다."
    ),
    POST_IT_RESTORE_FORBIDDEN(
        code = 403,
        message = "포스트잇을 복구할 권한이 없습니다."
    ),
    POST_IT_NOT_FOUND(
        code = 404,
        message = "포스트잇을 찾을 수 없습니다."
    ),
    POST_IT_RESTORE_EXPIRED(
        code = 409,
        message = "포스트잇을 복구할 수 있는 시간이 지났습니다."
    ),
    PERSONAL_ROLLING_PAPER_ALREADY_EXISTS(
        code = 409,
        message = "내 롤링 페이퍼가 이미 있습니다."
    )
}
