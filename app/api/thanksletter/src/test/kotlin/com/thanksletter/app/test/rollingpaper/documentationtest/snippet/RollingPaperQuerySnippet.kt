package com.thanksletter.app.test.rollingpaper.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.request.ParameterDescriptor
import org.springframework.restdocs.request.RequestDocumentation.parameterWithName

object RollingPaperQuerySnippet {

    private const val TAG = "롤링 페이퍼"
    private const val DETAIL_SUMMARY = "롤링 페이퍼 조회 API"
    private const val DETAIL_DESCRIPTION = "주인과 함께 쓰기 멤버가 롤링 페이퍼 정보와 삭제되거나 숨김 처리되지 않은 포스트잇을 조회합니다. 공유 링크 토큰은 나에게 받기는 주인에게만, 함께 쓰기는 모든 멤버에게 응답합니다. owner 는 내가 만든 롤링 페이퍼인지 여부이고, ownerNickname 은 롤링 페이퍼 주인의 닉네임입니다. 포스트잇의 mine 은 내가 작성했는지 여부이고, authorUserSeq 는 작성자의 사용자 식별자이며 익명 포스트잇은 빈 값입니다. 주인이 차단한 사용자의 포스트잇은 주인에게 응답하지 않습니다."
    private const val SHARED_DETAIL_SUMMARY = "공유 링크 롤링 페이퍼 조회 API"
    private const val SHARED_DETAIL_DESCRIPTION = "공유 링크로 들어온 사용자가 롤링 페이퍼를 조회합니다. 공유 링크를 공개 중지한 나에게 받기는 주인만 조회할 수 있고, 함께 쓰기는 멤버만 조회할 수 있습니다. 재발급 전의 공유 링크로는 조회할 수 없습니다."
    private const val SHARE_PREVIEW_SUMMARY = "공유 링크 함께 쓰기 미리보기 API"
    private const val SHARE_PREVIEW_DESCRIPTION = "함께 쓰기 공유 링크로 들어온 사용자가 참여하기 전에 제목, 만든 사람, 멤버 수, 내가 멤버인지, 참여할 때 비밀번호가 필요한지 조회합니다. 나에게 받기 공유 링크와 공개를 중지한 함께 쓰기는 멤버가 아니면 조회할 수 없습니다."
    private const val SHARE_LINK_PREVIEW_SUMMARY = "롤링 페이퍼 공유 링크 미리보기 API"
    private const val SHARE_LINK_PREVIEW_DESCRIPTION = "로그인 없이 공유 링크 토큰으로 롤링 페이퍼 제목과 주인의 닉네임, 프로필 사진 주소를 조회합니다. 카카오톡 공유 미리보기에 사용합니다. 나에게 받기와 함께 쓰기 모두 조회할 수 있습니다. 프로필 사진은 직접 등록한 사진이 있으면 일정 시간 동안만 유효한 열람 주소를, 없으면 카카오 프로필 사진 주소를 응답합니다. 주인이 탈퇴했으면 ownerNickname 과 ownerProfileImageUrl 은 null 입니다. 없거나 삭제되었거나 공개를 중지한 공유 링크와 재발급 전의 공유 링크는 404를 응답합니다."
    private const val MEMBERS_SUMMARY = "함께 쓰기 멤버 목록 조회 API"
    private const val MEMBERS_DESCRIPTION = "함께 쓰기 멤버가 멤버 목록을 조회합니다. 만든 사람을 먼저 두고 이어서 참여한 순서대로 응답하며, 나간 멤버와 탈퇴한 사용자는 제외합니다. owner 는 롤링 페이퍼를 만든 사람인지 여부입니다. 나에게 받기와 멤버가 아닌 사용자는 조회할 수 없습니다."
    private const val FRIEND_SUMMARY = "친구 나에게 받기 공유 링크 토큰 조회 API"
    private const val FRIEND_DESCRIPTION = "친구 목록에서 친구의 나에게 받기 롤링 페이퍼를 열 수 있도록 공유 링크 토큰을 조회합니다. 친구가 아니거나, 어느 한쪽이 차단했거나, 친구의 나에게 받기가 없거나 공유 링크를 공개 중지했으면 조회할 수 없습니다."
    private const val SUMMARIES_SUMMARY = "내 롤링 페이퍼 목록 조회 API"
    private const val SUMMARIES_DESCRIPTION = "첫 페이지는 맨 앞에 내 나에게 받기 롤링 페이퍼를 두고, 이어서 참여한 함께 쓰기 롤링 페이퍼를 최근에 생성된 순서로 조회합니다. limit 는 함께 쓰기에만 적용합니다. 응답 목록의 마지막 rollingPaperSeq 를 index 로 전달하면 다음 페이지를 조회하고, 함께 쓰기 개수가 limit 보다 적으면 마지막 페이지입니다. owner 는 내가 만든 롤링 페이퍼인지 여부이고, ownerNickname 은 롤링 페이퍼 주인의 닉네임입니다. 탈퇴한 주인의 닉네임은 빈 값입니다. postIts 는 삭제되거나 숨김 처리되지 않은 포스트잇의 아이디, 작성자 이름, 내가 작성했는지 여부, 색입니다. 주인이 차단한 사용자의 포스트잇은 주인에게 응답하지 않습니다."
    private val SUMMARIES_QUERY_PARAMETERS: List<ParameterDescriptor> = listOf(
        parameterWithName("index").description("이전 응답 목록의 마지막 rollingPaperSeq (첫 페이지는 생략)").optional(),
        parameterWithName("limit").description("한 번에 조회할 함께 쓰기 롤링 페이퍼 수 (1~50, 기본 20)").optional()
    )
    private val SHARE_TOKEN_PATH_PARAMETER: ParameterDescriptor = parameterWithName("shareToken").description("공유 링크 토큰")
    private val ROLLING_PAPER_ID_PATH_PARAMETER: ParameterDescriptor = parameterWithName("rollingPaperId").description("롤링 페이퍼 아이디")
    private val FRIEND_USER_SEQ_PATH_PARAMETER: ParameterDescriptor = parameterWithName("friendUserSeq").description("친구 사용자 식별자")

    fun createRollingPaperSummariesHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SUMMARIES_SUMMARY)
                .description(SUMMARIES_DESCRIPTION)
                .queryParameters(*SUMMARIES_QUERY_PARAMETERS.toTypedArray()),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperDetailHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(DETAIL_SUMMARY)
                .description(DETAIL_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperMembersHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(MEMBERS_SUMMARY)
                .description(MEMBERS_DESCRIPTION)
                .pathParameters(ROLLING_PAPER_ID_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createFriendRollingPaperHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(FRIEND_SUMMARY)
                .description(FRIEND_DESCRIPTION)
                .pathParameters(FRIEND_USER_SEQ_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperSharePreviewHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SHARE_PREVIEW_SUMMARY)
                .description(SHARE_PREVIEW_DESCRIPTION)
                .pathParameters(SHARE_TOKEN_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createSharedRollingPaperDetailHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SHARED_DETAIL_SUMMARY)
                .description(SHARED_DETAIL_DESCRIPTION)
                .pathParameters(SHARE_TOKEN_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createRollingPaperShareLinkPreviewHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(SHARE_LINK_PREVIEW_SUMMARY)
                .description(SHARE_LINK_PREVIEW_DESCRIPTION)
                .pathParameters(SHARE_TOKEN_PATH_PARAMETER),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
