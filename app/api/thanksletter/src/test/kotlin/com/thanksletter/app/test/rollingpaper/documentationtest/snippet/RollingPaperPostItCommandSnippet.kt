package com.thanksletter.app.test.rollingpaper.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object RollingPaperPostItCommandSnippet {

    private const val TAG = "롤링 페이퍼 포스트잇"
    private const val CREATE_SUMMARY = "포스트잇 작성 API"
    private const val CREATE_DESCRIPTION = "나에게 받기 주인과 함께 쓰기 멤버가 롤링 페이퍼 아이디로 포스트잇을 작성합니다. 익명으로 작성하면 작성자 이름을 익명으로 표시합니다."
    private val ROLLING_PAPER_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("rollingPaperId").description("롤링 페이퍼 아이디")
    private val CREATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("anonymous").description("익명 작성 여부"),
        fieldWithPath("authorName").description("작성자 이름 (최대 10자, 없으면 카카오 닉네임)").optional(),
        fieldWithPath("content").description("내용 (최대 300자)"),
        fieldWithPath("colorCode").description("색"),
        fieldWithPath("displayStyle").description("모양 (NOTE: 포스트잇, TEXT: 글씨만)"),
        fieldWithPath("textSize").description("글자 크기 (S, M, L)"),
        fieldWithPath("positionX").description("보드 안 가로 위치 (0 이상)"),
        fieldWithPath("positionY").description("보드 안 세로 위치 (0 이상)"),
        fieldWithPath("width").description("너비 (1 이상)"),
        fieldWithPath("height").description("높이 (1 이상)"),
        fieldWithPath("rotation").description("회전 각도 (-180~180)")
    )
    private const val SHARED_CREATE_SUMMARY = "공유 링크 포스트잇 작성 API"
    private const val SHARED_CREATE_DESCRIPTION = "공유 링크로 들어온 사용자가 포스트잇을 작성합니다. 공유 링크를 공개 중지했거나 재발급 전의 공유 링크면 작성할 수 없습니다."
    private val SHARE_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("shareToken").description("공유 링크 토큰")
    private const val UPDATE_SUMMARY = "포스트잇 수정 API"
    private const val UPDATE_DESCRIPTION = "작성자가 포스트잇의 내용, 색, 모양, 글자 크기, 너비와 높이를 수정합니다."
    private val UPDATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("content").description("내용 (최대 300자)"),
        fieldWithPath("colorCode").description("색"),
        fieldWithPath("displayStyle").description("모양 (NOTE: 포스트잇, TEXT: 글씨만)"),
        fieldWithPath("textSize").description("글자 크기 (S, M, L)"),
        fieldWithPath("width").description("너비 (1 이상)"),
        fieldWithPath("height").description("높이 (1 이상)")
    )
    private const val LAYOUT_UPDATE_SUMMARY = "포스트잇 배치 변경 API"
    private const val LAYOUT_UPDATE_DESCRIPTION = "작성자나 나에게 받기 주인이 포스트잇의 위치와 회전 각도를 변경합니다. 함께 쓰기는 작성자만 변경할 수 있습니다."
    private val LAYOUT_UPDATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("positionX").description("가로 위치 (0 이상)"),
        fieldWithPath("positionY").description("세로 위치 (0 이상)"),
        fieldWithPath("rotation").description("회전 각도 (-180 ~ 180)")
    )
    private const val REPORT_SUMMARY = "포스트잇 신고 API"
    private const val REPORT_DESCRIPTION = "롤링 페이퍼를 조회할 수 있는 사용자가 포스트잇을 신고합니다. 같은 사용자는 같은 포스트잇을 한 번만 신고할 수 있습니다."
    private val REPORT_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("reasonCode").description("신고 사유 (ABUSE: 욕설·비방, SEXUAL: 음란, SPAM: 스팸·광고, PRIVACY: 개인정보 노출, ETC: 기타)"),
        fieldWithPath("detail").description("신고 상세 내용 (최대 500자)").optional()
    )
    private const val DELETE_SUMMARY = "포스트잇 삭제 API"
    private const val DELETE_DESCRIPTION = "작성자나 롤링 페이퍼 주인이 포스트잇을 삭제합니다."
    private const val RESTORE_SUMMARY = "포스트잇 복구 API"
    private const val RESTORE_DESCRIPTION = "삭제한 지 10초 안에 포스트잇을 복구합니다."
    private val POST_IT_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("postItId").description("포스트잇 아이디")

    fun createPostItCreateHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(CREATE_SUMMARY)
                .description(CREATE_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER)
                .requestFields(CREATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }

    fun createSharedPostItCreateHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SHARED_CREATE_SUMMARY)
                .description(SHARED_CREATE_DESCRIPTION)
                .pathParameters(SHARE_TOKEN_PATH_PARAMETER)
                .requestFields(CREATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }

    fun createPostItUpdateHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(UPDATE_SUMMARY)
                .description(UPDATE_DESCRIPTION)
                .pathParameters(POST_IT_ID_PATH_PARAMETER)
                .requestFields(UPDATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }

    fun createPostItLayoutUpdateHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(LAYOUT_UPDATE_SUMMARY)
                .description(LAYOUT_UPDATE_DESCRIPTION)
                .pathParameters(POST_IT_ID_PATH_PARAMETER)
                .requestFields(LAYOUT_UPDATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }

    fun createPostItReportHandler(identifier: String): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(REPORT_SUMMARY)
                .description(REPORT_DESCRIPTION)
                .pathParameters(POST_IT_ID_PATH_PARAMETER)
                .requestFields(REPORT_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }

    fun createPostItDeleteHandler(identifier: String): RestDocumentationResultHandler {
        val handler = createHandler(
            identifier = identifier,
            summary = DELETE_SUMMARY,
            description = DELETE_DESCRIPTION
        )
        return handler
    }

    fun createPostItRestoreHandler(identifier: String): RestDocumentationResultHandler {
        val handler = createHandler(
            identifier = identifier,
            summary = RESTORE_SUMMARY,
            description = RESTORE_DESCRIPTION
        )
        return handler
    }

    private fun createHandler(
        identifier: String,
        summary: String,
        description: String
    ): RestDocumentationResultHandler {
        val handler = document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(summary)
                .description(description)
                .pathParameters(POST_IT_ID_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
        return handler
    }
}
