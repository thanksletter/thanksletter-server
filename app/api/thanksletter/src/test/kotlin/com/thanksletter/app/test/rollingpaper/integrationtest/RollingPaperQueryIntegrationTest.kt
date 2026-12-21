package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.FRIEND_ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 조회 통합 테스트")
internal class RollingPaperQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val MEMBER_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val EARLY_MEMBER_USER_SEQ = 4L
        private const val LEFT_MEMBER_USER_SEQ = 5L
        private const val WITHDRAWN_MEMBER_USER_SEQ = 6L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val SHARE_TOKEN = "rpAbc12345xxxxxxxxxxxxxxxxxxxxxx"
        private const val DELETED_ROLLING_PAPER_ID = "rpDel12345"
        private const val MISSING_ROLLING_PAPER_ID = "zZ9yY8xX7w"
        private const val VISIBLE_POST_IT_ID = "aB3xK9pQ2m"
        private const val DELETED_POST_IT_ID = "dL3xK9pQ2m"
        private const val HIDDEN_POST_IT_ID = "hD3xK9pQ2m"
        private const val FIRST_GROUP_ROLLING_PAPER_ID = "grFst12345"
        private const val SECOND_GROUP_ROLLING_PAPER_ID = "grSnd12345"
        private const val FRIEND_ROLLING_PAPER_ID = "frPer12345"
        private const val FRIEND_POST_IT_ID = "fP3xK9pQ2m"
        private const val DELETED_SHARE_TOKEN = "rpDel12345xxxxxxxxxxxxxxxxxxxxxx"
        private const val OWNER_PROFILE_IMAGE_URL = "https://image.example.com/owner.jpg"
        private val DELETED_AT: LocalDateTime = LocalDateTime.of(2026, 11, 27, 12, 0)
    }

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    private var rollingPaperSeq = 0L

    @BeforeEach
    fun setUp() {
        rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
    }

    @Test
    @DisplayName(value = "주인이 롤링 페이퍼를 조회하면 삭제되거나 숨김 처리되지 않은 포스트잇만 응답한다.")
    fun ownerRollingPaperDetailTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertPostIt(
            postItId = VISIBLE_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        insertPostIt(
            postItId = DELETED_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        updatePostItDeletion(
            postItId = DELETED_POST_IT_ID,
            deletedAt = DELETED_AT
        )
        insertPostIt(
            postItId = HIDDEN_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        updatePostItHidden(postItId = HIDDEN_POST_IT_ID)

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(ROLLING_PAPER_ID, rollingPaperDetail.rollingPaperId) },
            { assertEquals(PERSONAL, rollingPaperDetail.paperType) },
            { assertEquals(CREAM, rollingPaperDetail.backgroundColor) },
            { assertEquals(DOTS, rollingPaperDetail.backgroundPattern) },
            { assertEquals("가람", rollingPaperDetail.ownerNickname) },
            { assertEquals(listOf(VISIBLE_POST_IT_ID), rollingPaperDetail.postIts.map { it.postItId }) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇을 조회하면 작성자 식별자와 내가 작성했는지 여부를 응답한다.")
    fun postItAuthorTest() {
        insertPostIt(
            postItId = VISIBLE_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        insertPostIt(
            postItId = HIDDEN_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OWNER_USER_SEQ
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(listOf(OTHER_USER_SEQ, OWNER_USER_SEQ), rollingPaperDetail.postIts.map { it.authorUserSeq }) },
            { assertEquals(listOf(false, true), rollingPaperDetail.postIts.map { it.mine }) }
        )
    }

    @Test
    @DisplayName(value = "익명 포스트잇을 조회하면 작성자 식별자를 응답하지 않는다.")
    fun anonymousPostItAuthorTest() {
        insertPostIt(
            postItId = VISIBLE_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        jdbcTemplate.update(
            "UPDATE rolling_paper_post_it SET author_name = '익명' WHERE id = ?",
            VISIBLE_POST_IT_ID
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(listOf(VISIBLE_POST_IT_ID), rollingPaperDetail.postIts.map { it.postItId }) },
            { assertNull(rollingPaperDetail.postIts[0].authorUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "주인이 차단한 사용자의 포스트잇은 주인의 상세와 목록 조회에서 제외한다.")
    fun blockedAuthorPostItTest() {
        insertPostIt(
            postItId = VISIBLE_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        insertUserBlock(
            blockerUserSeq = OWNER_USER_SEQ,
            blockedUserSeq = OTHER_USER_SEQ
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertTrue(rollingPaperDetail.postIts.isEmpty()) },
            { assertTrue(rollingPaperSummaries[0].postIts.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "주인이 차단한 사용자의 익명 포스트잇은 작성자를 알 수 없도록 상세와 목록 조회에 포함한다.")
    fun blockedAnonymousAuthorPostItTest() {
        insertPostIt(
            postItId = VISIBLE_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        jdbcTemplate.update(
            "UPDATE rolling_paper_post_it SET author_name = '익명' WHERE id = ?",
            VISIBLE_POST_IT_ID
        )
        insertUserBlock(
            blockerUserSeq = OWNER_USER_SEQ,
            blockedUserSeq = OTHER_USER_SEQ
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(listOf(VISIBLE_POST_IT_ID), rollingPaperDetail.postIts.map { it.postItId }) },
            { assertEquals(listOf(VISIBLE_POST_IT_ID), rollingPaperSummaries[0].postIts.map { it.postItId }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자는 공유 링크로 나에게 받기를 조회할 수 있고 공유 링크 토큰은 응답받지 않는다.")
    fun otherUserSharedRollingPaperDetailTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
            shareToken = SHARE_TOKEN,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertAll(
            { assertEquals(ROLLING_PAPER_ID, rollingPaperDetail.rollingPaperId) },
            { assertEquals("가람", rollingPaperDetail.ownerNickname) },
            { assertNull(rollingPaperDetail.shareToken) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 아이디로 나에게 받기를 조회하면 CommonException이 발생한다.")
    fun otherUserPersonalRollingPaperDetailByIdTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "작성한 포스트잇이 없는 나에게 받기 멤버가 아이디로 조회하면 CommonException이 발생한다.")
    fun personalMemberWithoutPostItDetailByIdTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 멤버가 멤버 목록을 조회하면 CommonException이 발생한다.")
    fun personalMemberRollingPaperMembersTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 나에게 받기를 다른 사용자가 공유 링크로 조회하면 RollingPaperTypeException이 발생한다.")
    fun closedRollingPaperOtherUserDetailTest() {
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = SHARE_TOKEN,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인이 차단한 사용자가 공유 링크로 나에게 받기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun blockedVisitorSharedRollingPaperDetailTest() {
        insertUserBlock(
            blockerUserSeq = OWNER_USER_SEQ,
            blockedUserSeq = OTHER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = SHARE_TOKEN,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인과 친구를 삭제한 사이면 공유 링크로 나에게 받기를 조회할 때 RollingPaperTypeException이 발생한다.")
    fun deletedFriendSharedRollingPaperDetailTest() {
        insertFriends(
            source = OWNER_USER_SEQ,
            target = OTHER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = SHARE_TOKEN,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인과 친구인 사이면 공유 링크로 나에게 받기를 조회할 수 있다.")
    fun activeFriendSharedRollingPaperDetailTest() {
        insertFriends(
            source = OWNER_USER_SEQ,
            target = OTHER_USER_SEQ,
            deleted = false
        )

        val detail = rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
            shareToken = SHARE_TOKEN,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertEquals(ROLLING_PAPER_ID, detail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "주인을 차단한 사용자가 공유 링크로 나에게 받기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun blockingVisitorSharedRollingPaperDetailTest() {
        insertUserBlock(
            blockerUserSeq = OTHER_USER_SEQ,
            blockedUserSeq = OWNER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
                shareToken = SHARE_TOKEN,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인이 아이디로 조회하면 공유 링크 토큰을 응답받는다.")
    fun ownerRollingPaperDetailShareTokenTest() {
        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertAll(
            { assertEquals(SHARE_TOKEN, rollingPaperDetail.shareToken) },
            { assertTrue(rollingPaperDetail.owner) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 조회하면 만든 사람이 아니어도 공유 링크 토큰을 응답받는다.")
    fun memberGroupRollingPaperDetailShareTokenTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertAll(
            { assertEquals(SHARE_TOKEN, rollingPaperDetail.shareToken) },
            { assertFalse(rollingPaperDetail.owner) }
        )
    }

    @Test
    @DisplayName(value = "멤버가 아닌 사용자가 함께 쓰기 공유 링크를 미리 보면 제목, 만든 사람, 멤버 수, 비밀번호 필요 여부를 응답한다.")
    fun nonMemberSharePreviewTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )
        updateRollingPaperPasswordHash(
            rollingPaperId = ROLLING_PAPER_ID,
            passwordHash = "x".repeat(60)
        )

        val preview = rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
            shareToken = SHARE_TOKEN,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertAll(
            { assertEquals(ROLLING_PAPER_ID, preview.rollingPaperId) },
            { assertEquals(OWNER_USER_SEQ, preview.ownerUserSeq) },
            { assertEquals("가람", preview.ownerNickname) },
            { assertEquals(2L, preview.memberCount) },
            { assertFalse(preview.member) },
            { assertTrue(preview.passwordRequired) }
        )
    }

    @Test
    @DisplayName(value = "로그인하지 않고 공유 링크 미리보기를 조회하면 제목과 주인의 닉네임, 프로필 사진 주소를 응답한다.")
    fun shareLinkPreviewTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        jdbcTemplate.update(
            "UPDATE user_social_account SET profile_image_url = ? WHERE user_seq = ?",
            OWNER_PROFILE_IMAGE_URL,
            OWNER_USER_SEQ
        )

        val preview = rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = SHARE_TOKEN)

        assertAll(
            { assertEquals("생일", preview.title) },
            { assertEquals("가람", preview.ownerNickname) },
            { assertEquals(OWNER_PROFILE_IMAGE_URL, preview.ownerProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 공유 링크 미리보기를 조회하면 제목과 만든 사람의 닉네임을 응답한다.")
    fun groupShareLinkPreviewTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )

        val preview = rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = SHARE_TOKEN)

        assertAll(
            { assertEquals("생일", preview.title) },
            { assertEquals("가람", preview.ownerNickname) },
            { assertNull(preview.ownerProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "주인이 탈퇴한 공유 링크 미리보기를 조회하면 닉네임과 프로필 사진 주소는 null이다.")
    fun withdrawnOwnerShareLinkPreviewTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        updateUserDeleted(userSeq = OWNER_USER_SEQ)

        val preview = rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = SHARE_TOKEN)

        assertAll(
            { assertEquals("생일", preview.title) },
            { assertNull(preview.ownerNickname) },
            { assertNull(preview.ownerProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "공개를 중지한 공유 링크 미리보기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun closedShareLinkPreviewTest() {
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = SHARE_TOKEN)
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 공유 링크 미리보기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun deletedShareLinkPreviewTest() {
        insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OTHER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = DELETED_SHARE_TOKEN)
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 공유 링크를 미리 보면 멤버 여부를 응답한다.")
    fun memberSharePreviewTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        val preview = rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
            shareToken = SHARE_TOKEN,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertAll(
            { assertTrue(preview.member) },
            { assertFalse(preview.passwordRequired) }
        )
    }

    @Test
    @DisplayName(value = "공개를 중지한 함께 쓰기 공유 링크를 멤버가 아닌 사용자가 미리 보면 RollingPaperTypeException이 발생한다.")
    fun closedLinkSharePreviewTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
                shareToken = SHARE_TOKEN,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 공유 링크를 미리 보면 RollingPaperTypeException이 발생한다.")
    fun personalSharePreviewTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
                shareToken = SHARE_TOKEN,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 멤버 목록을 조회하면 만든 사람을 먼저 두고 사용자 식별자가 아닌 참여 순서대로 응답하며 나간 멤버와 탈퇴한 사용자는 제외한다.")
    fun rollingPaperMembersTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertUserSocialAccount(
            userSeq = MEMBER_USER_SEQ,
            nickname = "나래"
        )
        insertUserSocialAccount(
            userSeq = EARLY_MEMBER_USER_SEQ,
            nickname = "다솜"
        )
        insertUserSocialAccount(
            userSeq = LEFT_MEMBER_USER_SEQ,
            nickname = "라온"
        )
        insertUserSocialAccount(
            userSeq = WITHDRAWN_MEMBER_USER_SEQ,
            nickname = "마루"
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = EARLY_MEMBER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = LEFT_MEMBER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = WITHDRAWN_MEMBER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = LEFT_MEMBER_USER_SEQ
        )
        updateUserDeleted(userSeq = WITHDRAWN_MEMBER_USER_SEQ)

        val members = rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertAll(
            { assertEquals(listOf(OWNER_USER_SEQ, EARLY_MEMBER_USER_SEQ, MEMBER_USER_SEQ), members.map { it.userSeq }) },
            { assertEquals(listOf("가람", "다솜", "나래"), members.map { it.nickname }) },
            { assertEquals(listOf(true, false, false), members.map { it.owner }) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 멤버 목록을 조회하면 CommonException이 발생한다.")
    fun nonMemberRollingPaperMembersTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인이 멤버 목록을 조회하면 CommonException이 발생한다.")
    fun personalRollingPaperMembersTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 친구의 나에게 받기를 조회하면 공유 링크 토큰을 응답한다.")
    fun friendRollingPaperShareTokenTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertFriends(
            source = OTHER_USER_SEQ,
            target = OWNER_USER_SEQ,
            deleted = false
        )

        val shareToken = rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
            friendUserSeq = OWNER_USER_SEQ,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertEquals(SHARE_TOKEN, shareToken)
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자의 나에게 받기를 조회하면 RollingPaperTypeException이 발생한다.")
    fun nonFriendRollingPaperShareTokenTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 나를 차단했으면 친구의 나에게 받기를 조회할 때 RollingPaperTypeException이 발생한다.")
    fun blockedFriendRollingPaperShareTokenTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertFriends(
            source = OTHER_USER_SEQ,
            target = OWNER_USER_SEQ,
            deleted = false
        )
        insertUserBlock(
            blockerUserSeq = OWNER_USER_SEQ,
            blockedUserSeq = OTHER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "내가 친구를 차단했으면 친구의 나에게 받기를 조회할 때 RollingPaperTypeException이 발생한다.")
    fun blockingFriendRollingPaperShareTokenTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertFriends(
            source = OTHER_USER_SEQ,
            target = OWNER_USER_SEQ,
            deleted = false
        )
        insertUserBlock(
            blockerUserSeq = OTHER_USER_SEQ,
            blockedUserSeq = OWNER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구의 나에게 받기가 없으면 RollingPaperTypeException이 발생한다.")
    fun missingFriendRollingPaperShareTokenTest() {
        insertUserSocialAccount(
            userSeq = MEMBER_USER_SEQ,
            nickname = "나래"
        )
        insertFriends(
            source = OTHER_USER_SEQ,
            target = MEMBER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = MEMBER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 나에게 받기 공유 링크를 공개 중지했으면 RollingPaperTypeException이 발생한다.")
    fun closedFriendRollingPaperShareTokenTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertFriends(
            source = OTHER_USER_SEQ,
            target = OWNER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
                friendUserSeq = OWNER_USER_SEQ,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FRIEND_ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지해도 주인은 롤링 페이퍼를 조회할 수 있다.")
    fun closedRollingPaperOwnerDetailTest() {
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
        )

        assertEquals(ROLLING_PAPER_ID, rollingPaperDetail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 롤링 페이퍼를 조회할 수 있다.")
    fun groupMemberRollingPaperDetailTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertEquals(GROUP, rollingPaperDetail.paperType)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 함께 쓰기도 멤버는 조회할 수 있다.")
    fun closedGroupMemberRollingPaperDetailTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
        )

        assertEquals(ROLLING_PAPER_ID, rollingPaperDetail.rollingPaperId)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 조회하면 CommonException이 발생한다.")
    fun groupNonMemberRollingPaperDetailTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼를 주인이 조회해도 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperDetailTest() {
        insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = DELETED_ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 조회하면 RollingPaperTypeException이 발생한다.")
    fun missingRollingPaperDetailTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = MISSING_ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제 여부와 관계없이 조회하면 삭제된 롤링 페이퍼도 조회한다.")
    fun deletedRollingPaperEntityTest() {
        insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )

        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId = DELETED_ROLLING_PAPER_ID)

        assertEquals(DELETED_ROLLING_PAPER_ID, rollingPaper.rollingPaperId)
    }

    @Test
    @DisplayName(value = "첫 페이지를 조회하면 나에게 받기를 맨 앞에 두고 참여한 함께 쓰기를 최신 생성 순으로 응답한다.")
    fun rollingPaperSummariesFirstPageTest() {
        insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)
        insertGroupRollingPaper(rollingPaperId = SECOND_GROUP_ROLLING_PAPER_ID)

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(ROLLING_PAPER_ID, SECOND_GROUP_ROLLING_PAPER_ID, FIRST_GROUP_ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "조회 개수는 함께 쓰기에만 적용하고 첫 페이지에는 나에게 받기를 함께 응답한다.")
    fun rollingPaperSummariesLimitTest() {
        insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)
        insertGroupRollingPaper(rollingPaperId = SECOND_GROUP_ROLLING_PAPER_ID)

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 1
            )
        )

        assertEquals(listOf(ROLLING_PAPER_ID, SECOND_GROUP_ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "다음 페이지를 조회하면 나에게 받기 없이 기준보다 먼저 생성된 함께 쓰기만 응답한다.")
    fun rollingPaperSummariesNextPageTest() {
        insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)
        val secondGroupRollingPaperSeq = insertGroupRollingPaper(rollingPaperId = SECOND_GROUP_ROLLING_PAPER_ID)

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = secondGroupRollingPaperSeq,
                limit = 20
            )
        )

        assertEquals(listOf(FIRST_GROUP_ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "삭제된 함께 쓰기와 나간 함께 쓰기는 응답하지 않는다.")
    fun rollingPaperSummariesExcludeTest() {
        val firstGroupRollingPaperSeq = insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)
        insertGroupRollingPaper(rollingPaperId = SECOND_GROUP_ROLLING_PAPER_ID)
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = firstGroupRollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        updateRollingPaperDeletion(
            rollingPaperId = SECOND_GROUP_ROLLING_PAPER_ID,
            deletedAt = DELETED_AT
        )

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 커서 공유에 참여할 수 있다.")
    fun memberCursorTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )

        assertDoesNotThrow {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
            )
        }
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 커서 공유에 참여하면 CommonException이 발생한다.")
    fun nonMemberCursorTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인은 커서 공유에 참여할 수 있다.")
    fun personalRollingPaperOwnerCursorTest() {
        assertDoesNotThrow {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ)
            )
        }
    }

    @Test
    @DisplayName(value = "나에게 받기 방문자는 커서 공유에 참여할 수 있다.")
    fun personalRollingPaperVisitorCursorTest() {
        assertDoesNotThrow {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }
    }

    @Test
    @DisplayName(value = "링크가 닫힌 나에게 받기에 방문자가 커서 공유로 참여하면 RollingPaperTypeException이 발생한다.")
    fun closedPersonalRollingPaperCursorTest() {
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "주인이 차단한 방문자가 나에게 받기 커서 공유에 참여하면 RollingPaperTypeException이 발생한다.")
    fun blockedVisitorPersonalRollingPaperCursorTest() {
        insertUserBlock(
            blockerUserSeq = OWNER_USER_SEQ,
            blockedUserSeq = OTHER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "없는 롤링 페이퍼의 커서 공유에 참여하면 RollingPaperTypeException이 발생한다.")
    fun missingRollingPaperCursorTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperQueryService.validateRollingPaperCursorParticipant(
                rollingPaperId = MISSING_ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ)
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "포스트잇을 쓴 다른 사용자의 나에게 받기를 참여한 롤링 페이퍼로 응답한다.")
    fun authoredRollingPaperSummariesTest() {
        val friendRollingPaperSeq = insertRollingPaper(
            rollingPaperId = FRIEND_ROLLING_PAPER_ID,
            userSeq = OTHER_USER_SEQ,
            deleted = false
        )
        insertPostIt(
            postItId = FRIEND_POST_IT_ID,
            rollingPaperSeq = friendRollingPaperSeq,
            authorUserSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = friendRollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(ROLLING_PAPER_ID, FIRST_GROUP_ROLLING_PAPER_ID, FRIEND_ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "나간 다른 사용자의 나에게 받기는 포스트잇이 남아 있어도 참여한 롤링 페이퍼에서 제외한다.")
    fun leftAuthoredRollingPaperSummariesTest() {
        val friendRollingPaperSeq = insertRollingPaper(
            rollingPaperId = FRIEND_ROLLING_PAPER_ID,
            userSeq = OTHER_USER_SEQ,
            deleted = false
        )
        insertPostIt(
            postItId = FRIEND_POST_IT_ID,
            rollingPaperSeq = friendRollingPaperSeq,
            authorUserSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = friendRollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = friendRollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "다른 사용자의 나에게 받기에 쓴 포스트잇을 모두 삭제하면 참여한 롤링 페이퍼에서 제외한다.")
    fun deletedAuthoredRollingPaperSummariesTest() {
        val friendRollingPaperSeq = insertRollingPaper(
            rollingPaperId = FRIEND_ROLLING_PAPER_ID,
            userSeq = OTHER_USER_SEQ,
            deleted = false
        )
        insertPostIt(
            postItId = FRIEND_POST_IT_ID,
            rollingPaperSeq = friendRollingPaperSeq,
            authorUserSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = friendRollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        updatePostItDeletion(
            postItId = FRIEND_POST_IT_ID,
            deletedAt = DELETED_AT
        )

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "함께 쓰기와 포스트잇을 쓴 나에게 받기를 합쳐 최신 생성 순으로 조회 개수만큼 응답하고 다음 페이지를 이어서 응답한다.")
    fun mixedRollingPaperSummariesPageTest() {
        insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)
        val friendRollingPaperSeq = insertRollingPaper(
            rollingPaperId = FRIEND_ROLLING_PAPER_ID,
            userSeq = OTHER_USER_SEQ,
            deleted = false
        )
        listOf(FRIEND_POST_IT_ID, VISIBLE_POST_IT_ID).forEach { postItId ->
            insertPostIt(
                postItId = postItId,
                rollingPaperSeq = friendRollingPaperSeq,
                authorUserSeq = OWNER_USER_SEQ
            )
        }
        insertRollingPaperMember(
            rollingPaperSeq = friendRollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        insertGroupRollingPaper(rollingPaperId = SECOND_GROUP_ROLLING_PAPER_ID)

        val firstPage = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 2
            )
        )
        val secondPage = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = firstPage.last().rollingPaperSeq,
                limit = 2
            )
        )

        assertAll(
            { assertEquals(listOf(ROLLING_PAPER_ID, SECOND_GROUP_ROLLING_PAPER_ID, FRIEND_ROLLING_PAPER_ID), firstPage.map { it.rollingPaperId }) },
            { assertEquals(listOf(FIRST_GROUP_ROLLING_PAPER_ID), secondPage.map { it.rollingPaperId }) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇을 쓰지 않은 다른 사용자의 나에게 받기와 멤버가 아닌 함께 쓰기는 포스트잇을 썼더라도 목록에 응답하지 않는다.")
    fun unrelatedRollingPaperSummariesTest() {
        insertRollingPaper(
            rollingPaperId = FRIEND_ROLLING_PAPER_ID,
            userSeq = OTHER_USER_SEQ,
            deleted = false
        )
        val groupRollingPaperSeq = insertRollingPaper(
            rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID,
            userSeq = OTHER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)
        insertPostIt(
            postItId = FRIEND_POST_IT_ID,
            rollingPaperSeq = groupRollingPaperSeq,
            authorUserSeq = OWNER_USER_SEQ
        )

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(ROLLING_PAPER_ID), rollingPaperSummaries.map { it.rollingPaperId })
    }

    @Test
    @DisplayName(value = "포스트잇을 쓴 사용자는 아이디로 다른 사용자의 나에게 받기를 조회할 수 있고 공유 링크 토큰은 응답받지 않는다.")
    fun authorPersonalRollingPaperDetailTest() {
        insertPostIt(
            postItId = FRIEND_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )

        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = ROLLING_PAPER_ID,
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        )

        assertAll(
            { assertEquals(ROLLING_PAPER_ID, rollingPaperDetail.rollingPaperId) },
            { assertNull(rollingPaperDetail.shareToken) }
        )
    }

    @Test
    @DisplayName(value = "목록을 조회하면 롤링 페이퍼마다 주인 여부, 주인 닉네임, 삭제되거나 숨김 처리되지 않은 포스트잇을 작성 순서대로 응답한다.")
    fun rollingPaperSummariesPostItsTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "가람"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "나래"
        )
        val groupRollingPaperSeq = insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)
        insertPostIt(
            postItId = FRIEND_POST_IT_ID,
            rollingPaperSeq = groupRollingPaperSeq,
            authorUserSeq = OWNER_USER_SEQ
        )
        insertPostIt(
            postItId = VISIBLE_POST_IT_ID,
            rollingPaperSeq = groupRollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        insertPostIt(
            postItId = DELETED_POST_IT_ID,
            rollingPaperSeq = groupRollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        updatePostItDeletion(
            postItId = DELETED_POST_IT_ID,
            deletedAt = DELETED_AT
        )
        insertPostIt(
            postItId = HIDDEN_POST_IT_ID,
            rollingPaperSeq = groupRollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        updatePostItHidden(postItId = HIDDEN_POST_IT_ID)

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(listOf(true, false), rollingPaperSummaries.map { it.owner }) },
            { assertEquals(listOf("가람", "나래"), rollingPaperSummaries.map { it.ownerNickname }) },
            { assertEquals(listOf(emptyList(), listOf(FRIEND_POST_IT_ID, VISIBLE_POST_IT_ID)), rollingPaperSummaries.map { summary -> summary.postIts.map { it.postItId } }) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 롤링 페이퍼는 목록에서 주인 닉네임을 빈 값으로 응답한다.")
    fun withdrawnOwnerRollingPaperSummariesTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "나래"
        )
        updateUserDeleted(userSeq = OTHER_USER_SEQ)
        insertGroupRollingPaper(rollingPaperId = FIRST_GROUP_ROLLING_PAPER_ID)

        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals("", rollingPaperSummaries.last().ownerNickname)
    }

    @Test
    @DisplayName(value = "주인이 공개를 중지한 나에게 받기는 포스트잇을 쓴 사용자의 상세와 목록 조회에서 제외한다.")
    fun closedAuthoredRollingPaperTest() {
        insertPostIt(
            postItId = FRIEND_POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = OTHER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OTHER_USER_SEQ
        )
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<CommonException> {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
                rollingPaperId = ROLLING_PAPER_ID,
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
            )
        }
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(rollingPaperSummaries.isEmpty()) }
        )
    }

    private fun insertGroupRollingPaper(rollingPaperId: String): Long {
        val groupRollingPaperSeq = insertRollingPaper(
            rollingPaperId = rollingPaperId,
            userSeq = OTHER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = rollingPaperId)
        insertRollingPaperMember(
            rollingPaperSeq = groupRollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        return groupRollingPaperSeq
    }
}
