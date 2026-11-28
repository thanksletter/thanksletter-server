package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItLayoutUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItReportRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperUpdateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity.Companion.AUTHOR_NAME_MAX_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItReportJpaEntity.Companion.DETAIL_MAX_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.GROUP
import org.springframework.stereotype.Component

@Component
class RollingPaperClientValidator {

    companion object {
        private val ID_PATTERN = Regex(pattern = "^[A-Za-z0-9]{10}$")
        private val SHARE_TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{32}$")
        private val PASSWORD_PATTERN = Regex(pattern = "^[0-9]{4}$")
        private const val TITLE_MAX_LENGTH = 20
        private const val DESCRIPTION_MAX_LENGTH = 40
        private const val POST_IT_CONTENT_MAX_LENGTH = 300
        private const val ROTATION_MIN = -180
        private const val ROTATION_MAX = 180
        private const val MAX_PAGE_SIZE = 50
    }

    fun validateRollingPaperSummariesRequest(cursor: Cursor) {
        val index = cursor.index
        if (index != null && index <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "다음 페이지 정보가 올바르지 않습니다."
            )
        }
        if (cursor.limit < 1 || MAX_PAGE_SIZE < cursor.limit) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "한 번에 조회할 수 있는 롤링 페이퍼 수는 1개에서 50개입니다."
            )
        }
    }

    fun validatePostItId(postItId: String) {
        if (!ID_PATTERN.matches(input = postItId)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 Id가 올바르지 않습니다."
            )
        }
    }

    fun validateRollingPaperId(rollingPaperId: String) {
        if (!ID_PATTERN.matches(input = rollingPaperId)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "롤링 페이퍼 Id가 올바르지 않습니다."
            )
        }
    }

    fun validateShareToken(shareToken: String) {
        if (!SHARE_TOKEN_PATTERN.matches(input = shareToken)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "공유 링크가 올바르지 않습니다."
            )
        }
    }

    fun validateRollingPaperPostItCreateRequest(
        rollingPaperId: String,
        request: RollingPaperPostItCreateRequest
    ) {
        if (!ID_PATTERN.matches(input = rollingPaperId)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "롤링 페이퍼 Id가 올바르지 않습니다."
            )
        }
        validatePostItCreateFields(request = request)
    }

    fun validateSharedRollingPaperPostItCreateRequest(
        shareToken: String,
        request: RollingPaperPostItCreateRequest
    ) {
        if (!SHARE_TOKEN_PATTERN.matches(input = shareToken)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "공유 링크가 올바르지 않습니다."
            )
        }
        validatePostItCreateFields(request = request)
    }

    fun validateRollingPaperPostItUpdateRequest(
        postItId: String,
        request: RollingPaperPostItUpdateRequest
    ) {
        if (!ID_PATTERN.matches(input = postItId)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 Id가 올바르지 않습니다."
            )
        }
        if (request.content.isBlank() || POST_IT_CONTENT_MAX_LENGTH < request.content.codePointCount(0, request.content.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 내용이 올바르지 않습니다."
            )
        }
        if (request.width <= 0 || request.height <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 크기가 올바르지 않습니다."
            )
        }
    }

    fun validateRollingPaperPostItLayoutUpdateRequest(
        postItId: String,
        request: RollingPaperPostItLayoutUpdateRequest
    ) {
        if (!ID_PATTERN.matches(input = postItId)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 Id가 올바르지 않습니다."
            )
        }
        val positionX = request.positionX
        val positionY = request.positionY
        val rotation = request.rotation
        if (positionX == null || positionY == null || rotation == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 위치와 회전 각도를 입력해주세요."
            )
        }
        if (positionX < 0 || positionY < 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 위치가 올바르지 않습니다."
            )
        }
        if (rotation < ROTATION_MIN || ROTATION_MAX < rotation) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 회전 각도가 올바르지 않습니다."
            )
        }
    }

    fun validateRollingPaperPostItReportRequest(
        postItId: String,
        request: RollingPaperPostItReportRequest
    ) {
        if (!ID_PATTERN.matches(input = postItId)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 Id가 올바르지 않습니다."
            )
        }
        val detail = request.detail
        if (detail != null && DETAIL_MAX_LENGTH < detail.codePointCount(0, detail.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "신고 상세 내용은 500자 이하로 입력해주세요."
            )
        }
    }

    fun validateRollingPaperCreateRequest(request: RollingPaperCreateRequest) {
        if (request.paperType != GROUP) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "롤링 페이퍼 종류가 올바르지 않습니다."
            )
        }
        validateTitleAndDescription(
            title = request.title,
            description = request.description
        )
        if (request.password != null && !PASSWORD_PATTERN.matches(input = request.password)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "롤링 페이퍼 비밀번호가 올바르지 않습니다."
            )
        }
    }

    fun validateRollingPaperUpdateRequest(
        rollingPaperId: String,
        request: RollingPaperUpdateRequest
    ) {
        if (!ID_PATTERN.matches(input = rollingPaperId)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "롤링 페이퍼 Id가 올바르지 않습니다."
            )
        }
        validateTitleAndDescription(
            title = request.title,
            description = request.description
        )
    }

    private fun validateTitleAndDescription(
        title: String,
        description: String?
    ) {
        if (title.isBlank() || TITLE_MAX_LENGTH < title.codePointCount(0, title.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "롤링 페이퍼 제목이 올바르지 않습니다."
            )
        }
        if (description != null && DESCRIPTION_MAX_LENGTH < description.codePointCount(0, description.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "롤링 페이퍼 설명이 올바르지 않습니다."
            )
        }
    }

    private fun validatePostItCreateFields(request: RollingPaperPostItCreateRequest) {
        if (request.content.isBlank() || POST_IT_CONTENT_MAX_LENGTH < request.content.codePointCount(0, request.content.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 내용이 올바르지 않습니다."
            )
        }
        if (request.authorName != null && (request.authorName.isBlank() || AUTHOR_NAME_MAX_LENGTH < request.authorName.codePointCount(0, request.authorName.length))) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 작성자 이름이 올바르지 않습니다."
            )
        }
        if (request.positionX < 0 || request.positionY < 0 || request.width <= 0 || request.height <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 위치나 크기가 올바르지 않습니다."
            )
        }
        if (request.rotation < ROTATION_MIN || ROTATION_MAX < request.rotation) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "포스트잇 회전 각도가 올바르지 않습니다."
            )
        }
    }
}
