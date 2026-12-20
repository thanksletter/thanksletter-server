package com.thanksletter.app.core.rollingpaper.exception

import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy.LOCK_DURATION
import com.thanksletter.domain.rollingpaper.RollingPaperJoinLockPolicy.MAX_FAILED_ATTEMPTS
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
    ROLLING_PAPER_MEMBER_NOT_FOUND(
        code = 404,
        message = "롤링 페이퍼 멤버를 찾을 수 없습니다."
    ),
    ROLLING_PAPER_INVITATION_NOT_FOUND(
        code = 404,
        message = "롤링 페이퍼 초대를 찾을 수 없습니다."
    ),
    FRIEND_ROLLING_PAPER_NOT_FOUND(
        code = 404,
        message = "친구의 롤링 페이퍼를 찾을 수 없습니다."
    ),
    POST_IT_RESTORE_EXPIRED(
        code = 409,
        message = "포스트잇을 복구할 수 있는 시간이 지났습니다."
    ),
    PERSONAL_ROLLING_PAPER_UNDELETABLE(
        code = 409,
        message = "내 롤링 페이퍼는 삭제할 수 없습니다."
    ),
    PERSONAL_ROLLING_PAPER_ALREADY_EXISTS(
        code = 409,
        message = "이미 내 롤링 페이퍼가 있습니다."
    ),
    ROLLING_PAPER_RESTORE_EXPIRED(
        code = 409,
        message = "롤링 페이퍼를 복구할 수 있는 시간이 지났습니다."
    ),
    POST_IT_ALREADY_REPORTED(
        code = 409,
        message = "이미 신고한 포스트잇입니다."
    ),
    ROLLING_PAPER_PASSWORD_MISMATCH(
        code = 403,
        message = "롤링 페이퍼 비밀번호가 일치하지 않습니다."
    ),
    ALREADY_ROLLING_PAPER_MEMBER(
        code = 409,
        message = "이미 롤링 페이퍼 멤버입니다."
    ),
    ROLLING_PAPER_INVITATION_ALREADY_SENT(
        code = 409,
        message = "이미 초대한 사용자입니다."
    ),
    ROLLING_PAPER_INVITATION_ALREADY_HANDLED(
        code = 409,
        message = "이미 처리한 롤링 페이퍼 초대입니다."
    ),
    ROLLING_PAPER_JOIN_LOCKED(
        code = 429,
        message = "비밀번호를 ${MAX_FAILED_ATTEMPTS}번 틀려 ${LOCK_DURATION.toMinutes()}분 동안 참여할 수 없습니다."
    )
}
