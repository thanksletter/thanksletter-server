package com.thanksletter.app.test.rollingpaper.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperDetailDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperMemberDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperPostItDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperShareLinkPreviewDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperSharePreviewDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperSummaryDto
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.FRIEND_ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperPostItSummaryDto
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createFriendRollingPaperHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createRollingPaperDetailHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createRollingPaperMembersHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createRollingPaperShareLinkPreviewHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createRollingPaperSharePreviewHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createRollingPaperSummariesHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createSharedRollingPaperDetailHandler
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.YELLOW
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.M
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 조회 문서화 테스트")
internal class RollingPaperQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val SUMMARIES_PATH = "/api/rolling-papers"
        private val ROLLING_PAPER_SUMMARIES = listOf(
            RollingPaperSummaryDto(
                rollingPaperSeq = 3L,
                rollingPaperId = "psAbc12345",
                paperType = PERSONAL,
                title = "생일",
                description = null,
                backgroundColor = CREAM,
                backgroundPattern = DOTS,
                owner = true,
                ownerNickname = "가람",
                postIts = listOf(
                    RollingPaperPostItSummaryDto(
                        rollingPaperSeq = 3L,
                        postItId = "aB3xK9pQ2m",
                        authorUserSeq = 2L,
                        authorName = "지민",
                        colorCode = YELLOW
                    )
                )
            ),
            RollingPaperSummaryDto(
                rollingPaperSeq = 2L,
                rollingPaperId = "rpAbc12345",
                paperType = GROUP,
                title = "개발팀 송년회",
                description = "한 해 고마웠어요",
                backgroundColor = MINT,
                backgroundPattern = GRID,
                owner = false,
                ownerNickname = "나래",
                postIts = emptyList()
            )
        )
        private const val DETAIL_PATH = "/api/rolling-papers/{rollingPaperId}"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val MEMBERS_PATH = "/api/rolling-papers/{rollingPaperId}/members"
        private val ROLLING_PAPER_MEMBERS = listOf(
            RollingPaperMemberDto(
                userSeq = 1L,
                nickname = "가람",
                owner = true
            ),
            RollingPaperMemberDto(
                userSeq = 2L,
                nickname = "나래",
                owner = false
            )
        )
        private const val FRIEND_PATH = "/api/rolling-papers/friends/{friendUserSeq}"
        private const val FRIEND_USER_SEQ = 2L
        private const val SHARED_DETAIL_PATH = "/api/rolling-papers/shared/{shareToken}"
        private const val SHARE_PREVIEW_PATH = "/api/rolling-papers/shared/{shareToken}/preview"
        private val SHARE_PREVIEW = RollingPaperSharePreviewDto(
            rollingPaperId = "rpAbc12345",
            title = "개발팀 송년회",
            ownerUserSeq = 1L,
            ownerNickname = "가람",
            memberCount = 3L,
            member = false,
            passwordRequired = true
        )
        private const val SHARE_TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
        private const val SHARE_LINK_PREVIEW_PATH = "/api/rolling-papers/share/{shareToken}/preview"
        private val SHARE_LINK_PREVIEW = RollingPaperShareLinkPreviewDto(
            title = "개발팀 송년회",
            ownerNickname = "가람",
            ownerProfileImageUrl = "https://image.example.com/owner.jpg"
        )
        private val ROLLING_PAPER_DETAIL = RollingPaperDetailDto(
            rollingPaperId = ROLLING_PAPER_ID,
            paperType = GROUP,
            title = "개발팀 송년회",
            description = "한 해 고마웠어요",
            backgroundColor = MINT,
            backgroundPattern = GRID,
            shareToken = SHARE_TOKEN,
            owner = true,
            ownerNickname = "가람",
            postIts = listOf(
                RollingPaperPostItDto(
                    postItId = "aB3xK9pQ2m",
                    authorUserSeq = 2L,
                    authorName = "지민",
                    mine = false,
                    content = "올해도 고마웠어",
                    colorCode = YELLOW,
                    displayStyle = NOTE,
                    textSize = M,
                    positionX = 100,
                    positionY = 120,
                    width = 220,
                    height = 140,
                    rotation = -3
                )
            )
        )
    }

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Test
    @DisplayName(value = "롤링 페이퍼 조회에 성공하면 200 응답을 받는다.")
    fun rollingPaperDetailOkDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = any(),
                tlUser = any()
            )
        } returns ROLLING_PAPER_DETAIL

        mockMvc.perform(get(DETAIL_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.ownerNickname").value(ROLLING_PAPER_DETAIL.ownerNickname))
            .andDo(createRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "주인도 함께 쓰기 멤버도 아닌 사용자가 아이디로 조회하면 403 응답을 받는다.")
    fun forbiddenRollingPaperDetailDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = any(),
                tlUser = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
        )

        mockMvc.perform(get(DETAIL_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 롤링 페이퍼를 조회하면 404 응답을 받는다.")
    fun missingRollingPaperDetailNotFoundDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = any(),
                tlUser = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(get(DETAIL_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버 목록 조회에 성공하면 200 응답을 받는다.")
    fun rollingPaperMembersOkDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = any(),
                tlUser = any()
            )
        } returns ROLLING_PAPER_MEMBERS

        mockMvc.perform(get(MEMBERS_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.length()").value(ROLLING_PAPER_MEMBERS.size))
            .andExpect(jsonPath("$.data[0].userSeq").value(ROLLING_PAPER_MEMBERS[0].userSeq))
            .andExpect(jsonPath("$.data[0].nickname").value(ROLLING_PAPER_MEMBERS[0].nickname))
            .andExpect(jsonPath("$.data[0].owner").value(ROLLING_PAPER_MEMBERS[0].owner))
            .andExpect(jsonPath("$.data[1].userSeq").value(ROLLING_PAPER_MEMBERS[1].userSeq))
            .andExpect(jsonPath("$.data[1].nickname").value(ROLLING_PAPER_MEMBERS[1].nickname))
            .andExpect(jsonPath("$.data[1].owner").value(ROLLING_PAPER_MEMBERS[1].owner))
            .andDo(createRollingPaperMembersHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "나에게 받기이거나 함께 쓰기 멤버가 아닌 사용자가 멤버 목록을 조회하면 403 응답을 받는다.")
    fun forbiddenRollingPaperMembersDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = any(),
                tlUser = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 멤버를 조회할 권한이 없습니다."
        )

        mockMvc.perform(get(MEMBERS_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperMembersHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 롤링 페이퍼의 멤버 목록을 조회하면 404 응답을 받는다.")
    fun missingRollingPaperMembersNotFoundDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = any(),
                tlUser = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(get(MEMBERS_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperMembersHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구의 나에게 받기 공유 링크 토큰 조회에 성공하면 200 응답을 받는다.")
    fun friendRollingPaperOkDocumentationTest() {
        every {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = any(),
                tlUser = any()
            )
        } returns SHARE_TOKEN

        mockMvc.perform(get(FRIEND_PATH, FRIEND_USER_SEQ))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.shareToken").value(SHARE_TOKEN))
            .andDo(createFriendRollingPaperHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구가 아니거나 친구의 나에게 받기를 열 수 없으면 404 응답을 받는다.")
    fun friendRollingPaperNotFoundDocumentationTest() {
        every {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = any(),
                tlUser = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = FRIEND_ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(get(FRIEND_PATH, FRIEND_USER_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createFriendRollingPaperHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크로 롤링 페이퍼 조회에 성공하면 200 응답을 받는다.")
    fun sharedRollingPaperDetailOkDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = any(),
                tlUser = any()
            )
        } returns ROLLING_PAPER_DETAIL

        mockMvc.perform(get(SHARED_DETAIL_PATH, SHARE_TOKEN))
            .andExpect(status().isOk)
            .andDo(createSharedRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 공유 링크로 조회하면 403 응답을 받는다.")
    fun forbiddenSharedRollingPaperDetailDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = any(),
                tlUser = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
        )

        mockMvc.perform(get(SHARED_DETAIL_PATH, SHARE_TOKEN))
            .andExpect(status().isForbidden)
            .andDo(createSharedRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "재발급 전의 공유 링크로 조회하거나 공개를 중지한 나에게 받기를 주인이 아닌 사용자가 조회하면 404 응답을 받는다.")
    fun missingSharedRollingPaperDetailNotFoundDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = any(),
                tlUser = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(get(SHARED_DETAIL_PATH, SHARE_TOKEN))
            .andExpect(status().isNotFound)
            .andDo(createSharedRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내 롤링 페이퍼 목록 조회에 성공하면 200 응답을 받는다.")
    fun rollingPaperSummariesOkDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns ROLLING_PAPER_SUMMARIES

        mockMvc.perform(
            get(SUMMARIES_PATH)
                .param("limit", "20")
        )
            .andExpect(status().isOk)
            .andDo(createRollingPaperSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크 함께 쓰기 미리보기에 성공하면 200 응답을 받는다.")
    fun rollingPaperSharePreviewOkDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
                shareToken = any(),
                tlUser = any()
            )
        } returns SHARE_PREVIEW

        mockMvc.perform(get(SHARE_PREVIEW_PATH, SHARE_TOKEN))
            .andExpect(status().isOk)
            .andDo(createRollingPaperSharePreviewHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "나에게 받기나 공개를 중지한 함께 쓰기 공유 링크를 미리 보면 404 응답을 받는다.")
    fun missingRollingPaperSharePreviewNotFoundDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
                shareToken = any(),
                tlUser = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(get(SHARE_PREVIEW_PATH, SHARE_TOKEN))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperSharePreviewHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "로그인 없이 롤링 페이퍼 공유 링크 미리보기에 성공하면 200 응답을 받는다.")
    fun rollingPaperShareLinkPreviewOkDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = SHARE_TOKEN)
        } returns SHARE_LINK_PREVIEW

        mockMvc.perform(get(SHARE_LINK_PREVIEW_PATH, SHARE_TOKEN))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.title").value(SHARE_LINK_PREVIEW.title))
            .andExpect(jsonPath("$.data.ownerNickname").value(SHARE_LINK_PREVIEW.ownerNickname))
            .andExpect(jsonPath("$.data.ownerProfileImageUrl").value(SHARE_LINK_PREVIEW.ownerProfileImageUrl))
            .andDo(createRollingPaperShareLinkPreviewHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없거나 공개를 중지한 공유 링크를 미리 보면 404 응답을 받는다.")
    fun missingRollingPaperShareLinkPreviewNotFoundDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = SHARE_TOKEN)
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(get(SHARE_LINK_PREVIEW_PATH, SHARE_TOKEN))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperShareLinkPreviewHandler(identifier = IDENTIFIER))
    }
}
