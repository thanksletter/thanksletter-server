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

object RollingPaperCommandSnippet {

    private const val TAG = "롤링 페이퍼"
    private const val CREATE_SUMMARY = "롤링 페이퍼 생성 API"
    private const val CREATE_DESCRIPTION = "로그인한 사용자가 함께 쓰기 또는 나에게 받기 롤링 페이퍼를 생성합니다. 나에게 받기는 가입할 때 생성되고, 없는 경우에만 한 장 생성할 수 있습니다."
    private val CREATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("paperType").description("종류 (GROUP: 함께 쓰기)"),
        fieldWithPath("title").description("제목 (최대 20자)"),
        fieldWithPath("description").description("설명 (최대 40자)").optional(),
        fieldWithPath("backgroundColor").description("배경 색"),
        fieldWithPath("backgroundPattern").description("배경 무늬"),
        fieldWithPath("password").description("함께 쓰기 비밀번호 (숫자 4자리)").optional()
    )
    private const val UPDATE_SUMMARY = "롤링 페이퍼 수정 API"
    private const val UPDATE_DESCRIPTION = "롤링 페이퍼를 만든 사용자가 제목, 설명, 배경 색, 배경 무늬를 수정합니다."
    private const val LINK_STATUS_UPDATE_SUMMARY = "공유 링크 공개 상태 변경 API"
    private const val LINK_STATUS_UPDATE_DESCRIPTION = "롤링 페이퍼를 만든 사용자가 공유 링크 공개를 중지하거나 다시 공개합니다. 공개를 중지한 나에게 받기는 주인만 확인할 수 있고, 다시 공개하면 같은 링크로 들어갈 수 있습니다."
    private val LINK_STATUS_UPDATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("linkStatus").description("공유 링크 공개 상태 (OPEN: 공개, CLOSED: 공개 중지)")
    )
    private const val SHARE_TOKEN_REISSUE_SUMMARY = "공유 링크 재발급 API"
    private const val SHARE_TOKEN_REISSUE_DESCRIPTION = "롤링 페이퍼를 만든 사용자가 공유 링크 토큰을 새로 발급하고 새 토큰의 ShortURL을 함께 응답합니다. 이전 공유 링크로는 조회와 포스트잇 작성을 할 수 없고, 이미 작성된 포스트잇은 그대로 유지됩니다."
    private const val SHARE_LINK_ISSUE_SUMMARY = "공유 링크 ShortURL 발급 API"
    private const val SHARE_LINK_ISSUE_DESCRIPTION = "롤링 페이퍼를 만든 사용자가 현재 공유 링크 토큰과 ShortURL을 발급받습니다. 같은 토큰은 항상 같은 ShortURL을 응답합니다."
    private const val DELETE_SUMMARY = "롤링 페이퍼 삭제 API"
    private const val DELETE_DESCRIPTION = "함께 쓰기를 만든 사용자가 롤링 페이퍼를 삭제합니다. 나에게 받기는 삭제할 수 없습니다."
    private const val RESTORE_SUMMARY = "롤링 페이퍼 복구 API"
    private const val RESTORE_DESCRIPTION = "삭제한 지 30초 안에 롤링 페이퍼를 복구합니다. 포스트잇과 멤버도 그대로 복구됩니다."
    private const val JOIN_SUMMARY = "공유 링크 함께 쓰기 참여 API"
    private const val JOIN_DESCRIPTION = "함께 쓰기 공유 링크로 들어온 사용자가 멤버로 참여하고 롤링 페이퍼 아이디를 응답받습니다. 비밀번호가 있는 함께 쓰기는 같은 비밀번호를 보내야 합니다. 이미 멤버면 그대로 롤링 페이퍼 아이디를 응답하고, 나갔던 멤버는 다시 참여합니다. 내보낸 멤버는 함께 쓰기를 만든 사용자가 다시 초대해야 참여할 수 있습니다. 비밀번호를 3번 틀리면 30분 동안 참여할 수 없습니다. 받은 참여 요청이 있으면 수락 상태로 바뀝니다."
    private const val SHARE_FRIEND_SUMMARY = "공유 링크 친구 맺기 API"
    private const val SHARE_FRIEND_DESCRIPTION = "롤링 페이퍼 공유 링크로 들어온 사용자가 롤링 페이퍼를 만든 사용자와 즉시 친구를 맺고, 새로 친구가 되었는지와 만든 사용자의 닉네임을 응답받습니다. 대기 중인 친구 요청은 수락 상태로 바뀌고, 새로 친구가 되면 만든 사용자에게 친구 추가 알림을 보냅니다. 내 롤링 페이퍼, 이미 친구인 사용자, 어느 한쪽이 차단한 사용자, 탈퇴한 사용자와는 친구를 맺지 않고 friendAdded를 false로 응답합니다."
    private val SHARE_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("shareToken").description("공유 링크 토큰")
    private val JOIN_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("password").description("함께 쓰기 비밀번호 (숫자 4자리, 비밀번호가 없으면 생략)").optional()
    )
    private const val LEAVE_SUMMARY = "롤링 페이퍼 나가기 API"
    private const val LEAVE_DESCRIPTION = "함께 쓰기 멤버와 다른 사용자의 나에게 받기에 포스트잇을 작성한 멤버가 롤링 페이퍼에서 나갑니다. 나에게 받기는 포스트잇을 다시 작성하면 다시 멤버가 됩니다. 나간 롤링 페이퍼는 내 롤링 페이퍼 목록에 표시되지 않고, 작성한 포스트잇은 그대로 유지됩니다. 롤링 페이퍼를 만든 사용자는 나갈 수 없습니다."
    private const val MEMBER_REMOVE_SUMMARY = "롤링 페이퍼 멤버 내보내기 API"
    private const val MEMBER_REMOVE_DESCRIPTION = "함께 쓰기를 만든 사용자가 멤버를 내보냅니다. 내보낸 멤버는 공유 링크로 다시 참여할 수 없습니다. 롤링 페이퍼를 조회하거나 포스트잇을 작성할 수 없고, 이미 작성한 포스트잇은 그대로 유지됩니다. 함께 쓰기를 만든 사용자는 자신을 내보낼 수 없습니다."
    private val ROLLING_PAPER_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("rollingPaperId").description("롤링 페이퍼 아이디")
    private val MEMBER_USER_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("memberUserSeq").description("내보낼 멤버의 사용자 식별자")
    private val UPDATE_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("title").description("제목 (최대 20자)"),
        fieldWithPath("description").description("설명 (최대 40자)").optional(),
        fieldWithPath("backgroundColor").description("배경 색"),
        fieldWithPath("backgroundPattern").description("배경 무늬")
    )

    fun createRollingPaperCreateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(CREATE_SUMMARY)
                .description(CREATE_DESCRIPTION)
                .requestFields(CREATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(UPDATE_SUMMARY)
                .description(UPDATE_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER)
                .requestFields(UPDATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperLinkStatusUpdateHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(LINK_STATUS_UPDATE_SUMMARY)
                .description(LINK_STATUS_UPDATE_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER)
                .requestFields(LINK_STATUS_UPDATE_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperShareTokenReissueHandler(identifier: String): RestDocumentationResultHandler {
        return createPathOnlyHandler(
            identifier = identifier,
            summary = SHARE_TOKEN_REISSUE_SUMMARY,
            description = SHARE_TOKEN_REISSUE_DESCRIPTION
        )
    }

    fun createRollingPaperShareLinkIssueHandler(identifier: String): RestDocumentationResultHandler {
        return createPathOnlyHandler(
            identifier = identifier,
            summary = SHARE_LINK_ISSUE_SUMMARY,
            description = SHARE_LINK_ISSUE_DESCRIPTION
        )
    }

    fun createRollingPaperDeleteHandler(identifier: String): RestDocumentationResultHandler {
        return createPathOnlyHandler(
            identifier = identifier,
            summary = DELETE_SUMMARY,
            description = DELETE_DESCRIPTION
        )
    }

    fun createRollingPaperRestoreHandler(identifier: String): RestDocumentationResultHandler {
        return createPathOnlyHandler(
            identifier = identifier,
            summary = RESTORE_SUMMARY,
            description = RESTORE_DESCRIPTION
        )
    }

    fun createRollingPaperLeaveHandler(identifier: String): RestDocumentationResultHandler {
        return createPathOnlyHandler(
            identifier = identifier,
            summary = LEAVE_SUMMARY,
            description = LEAVE_DESCRIPTION
        )
    }

    fun createRollingPaperMemberRemoveHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(MEMBER_REMOVE_SUMMARY)
                .description(MEMBER_REMOVE_DESCRIPTION)
                .pathParameters(
                    ROLLING_PAPER_ID_PATH_PARAMETER,
                    MEMBER_USER_SEQ_PATH_PARAMETER
                ),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperJoinHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(JOIN_SUMMARY)
                .description(JOIN_DESCRIPTION)
                .pathParameters(SHARE_TOKEN_PATH_PARAMETER)
                .requestFields(JOIN_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperShareFriendHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SHARE_FRIEND_SUMMARY)
                .description(SHARE_FRIEND_DESCRIPTION)
                .pathParameters(SHARE_TOKEN_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    private fun createPathOnlyHandler(
        identifier: String,
        summary: String,
        description: String
    ): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(summary)
                .description(description)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
