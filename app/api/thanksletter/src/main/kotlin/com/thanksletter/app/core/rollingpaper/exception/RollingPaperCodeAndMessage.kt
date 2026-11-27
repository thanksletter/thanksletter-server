package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class RollingPaperCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    POST_IT_NOT_FOUND(
        code = 404,
        message = "포스트잇을 찾을 수 없습니다."
    ),
    ROLLING_PAPER_NOT_FOUND(
        code = 404,
        message = "롤링 페이퍼를 찾을 수 없습니다."
    ),
    POST_IT_RESTORE_EXPIRED(
        code = 409,
        message = "포스트잇을 복구할 수 있는 시간이 지났습니다."
    ),
    PERSONAL_ROLLING_PAPER_UNDELETABLE(
        code = 409,
        message = "내 롤링 페이퍼는 삭제할 수 없습니다."
    ),
    ROLLING_PAPER_RESTORE_EXPIRED(
        code = 409,
        message = "롤링 페이퍼를 복구할 수 있는 시간이 지났습니다."
    ),
    ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED(
        code = 429,
        message = "비밀번호를 여러 번 틀렸습니다. 잠시 후 다시 시도해 주세요."
    )
}
