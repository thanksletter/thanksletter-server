package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.image.ImageType.USER_PROFILE
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 사용자 조회 통합 테스트")
internal class UserQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val ABSENT_USER_SEQ = 999L
        private const val UID = "A1B2C3"
        private const val NICKNAME = "지민"
        private const val SEARCHED_NICKNAME = "가람"
        private const val PROFILE_IMAGE_URL = "https://image.example.com/profile.jpg"
        private const val PROFILE_IMAGE_FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private const val FRIEND_USER_SEQ = 2L
        private const val BLOCKED_USER_SEQ = 3L
        private const val WITHDRAWN_USER_SEQ = 4L
        private val CREATED_AT: LocalDateTime = LocalDateTime.of(2026, 12, 1, 9, 0)
    }

    @Autowired
    private lateinit var userQueryService: UserQueryUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = NICKNAME
        )
    }

    @Test
    @DisplayName(value = "내 정보를 조회하면 UID, 닉네임, 프로필 사진 주소, 설정 값을 응답한다.")
    fun userProfileFindTest() {
        jdbcTemplate.update(
            "UPDATE user_social_account SET profile_image_url = ? WHERE user_seq = ?",
            PROFILE_IMAGE_URL,
            USER_SEQ
        )
        jdbcTemplate.update(
            "UPDATE user SET uid = ? WHERE seq = ?",
            UID,
            USER_SEQ
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(USER_SEQ, userProfile.userSeq) },
            { assertEquals(UID, userProfile.uid) },
            { assertEquals(NICKNAME, userProfile.nickname) },
            { assertEquals(PROFILE_IMAGE_URL, userProfile.profileImageUrl) },
            { assertTrue(userProfile.friendListPublic) },
            { assertTrue(userProfile.invitationAutoFriend) },
            { assertFalse(userProfile.phoneVerified) }
        )
    }

    @Test
    @DisplayName(value = "카카오 프로필 사진이 없으면 프로필 사진 주소는 null이다.")
    fun emptyProfileImageUrlTest() {
        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertNull(userProfile.profileImageUrl)
    }

    @Test
    @DisplayName(value = "휴대폰 번호를 인증한 사용자면 휴대폰 번호 인증 여부가 참이다.")
    fun phoneVerifiedTest() {
        jdbcTemplate.update(
            "UPDATE user SET phone_number = ? WHERE seq = ?",
            "encrypted-phone-number",
            USER_SEQ
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertTrue(userProfile.phoneVerified)
    }

    @Test
    @DisplayName(value = "약관 동의 기록이 없는 사용자면 약관 동의 여부가 거짓이다.")
    fun termsNotAgreedTest() {
        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertFalse(userProfile.termsAgreed)
    }

    @Test
    @DisplayName(value = "서비스 이용약관과 개인정보 수집·이용 동의 모두 현재 버전에 동의한 사용자면 약관 동의 여부가 참이다.")
    fun termsAgreedTest() {
        insertUserTermsAgreement(
            userSeq = USER_SEQ,
            termsCode = SERVICE.name,
            termsVersion = SERVICE.version
        )
        insertUserTermsAgreement(
            userSeq = USER_SEQ,
            termsCode = PRIVACY.name,
            termsVersion = PRIVACY.version
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertTrue(userProfile.termsAgreed)
    }

    @Test
    @DisplayName(value = "서비스 이용약관에만 동의한 사용자면 약관 동의 여부가 거짓이다.")
    fun serviceTermsOnlyAgreedTest() {
        insertUserTermsAgreement(
            userSeq = USER_SEQ,
            termsCode = SERVICE.name,
            termsVersion = SERVICE.version
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertFalse(userProfile.termsAgreed)
    }

    @Test
    @DisplayName(value = "서비스 이용약관과 개인정보 수집·이용 동의 모두 현재 버전에 동의했으면 현재 약관 동의 확인 결과가 참이다.")
    fun allCurrentTermsAgreementExistsTest() {
        insertUserTermsAgreement(
            userSeq = USER_SEQ,
            termsCode = SERVICE.name,
            termsVersion = SERVICE.version
        )
        insertUserTermsAgreement(
            userSeq = USER_SEQ,
            termsCode = PRIVACY.name,
            termsVersion = PRIVACY.version
        )

        val termsAgreed = userQueryService.existsAllCurrentTermsAgreementByUserSeq(userSeq = USER_SEQ)

        assertTrue(termsAgreed)
    }

    @Test
    @DisplayName(value = "약관 동의 기록이 없으면 현재 약관 동의 확인 결과가 거짓이다.")
    fun allCurrentTermsAgreementNotExistsTest() {
        val termsAgreed = userQueryService.existsAllCurrentTermsAgreementByUserSeq(userSeq = USER_SEQ)

        assertFalse(termsAgreed)
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자면 UserNotFoundException이 발생한다.")
    fun withdrawnUserProfileRejectionTest() {
        jdbcTemplate.update(
            "UPDATE user SET deleted = TRUE WHERE seq = ?",
            USER_SEQ
        )

        val exception = assertThrows<UserTypeException> {
            userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "내 통계를 조회하면 받은 쪽지, 보낸 쪽지, 친구, 내 롤링 페이퍼 포스트잇, 내가 만든 롤링 페이퍼 개수를 응답한다.")
    fun userStatsFindTest() {
        insertUserSocialAccount(
            userSeq = FRIEND_USER_SEQ,
            nickname = "민준"
        )
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )
        repeat(times = 2) { insertReceivedNote(senderUserSeq = FRIEND_USER_SEQ) }
        insertSentNote(recipientUserSeq = FRIEND_USER_SEQ)
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = "mine000001",
            userSeq = USER_SEQ,
            deleted = false
        )
        insertPostIt(
            postItId = "postit0001",
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = FRIEND_USER_SEQ
        )
        insertPostIt(
            postItId = "postit0002",
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = null
        )

        val userStats = userQueryService.findUserStats(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(2L, userStats.receivedNoteCount) },
            { assertEquals(1L, userStats.sentNoteCount) },
            { assertEquals(1L, userStats.friendCount) },
            { assertEquals(2L, userStats.postItCount) },
            { assertEquals(1L, userStats.rollingPaperCount) }
        )
    }

    @Test
    @DisplayName(value = "목록에서 보이지 않는 쪽지, 친구, 포스트잇은 개수에서 제외한다.")
    fun hiddenItemsExcludedStatsTest() {
        insertUserSocialAccount(
            userSeq = BLOCKED_USER_SEQ,
            nickname = "차단"
        )
        insertUserSocialAccount(
            userSeq = WITHDRAWN_USER_SEQ,
            nickname = "탈퇴"
        )
        insertUserBlock(
            blockerUserSeq = USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        insertFriends(
            source = USER_SEQ,
            target = BLOCKED_USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = USER_SEQ,
            target = WITHDRAWN_USER_SEQ,
            deleted = false
        )
        jdbcTemplate.update(
            "UPDATE user SET deleted = TRUE WHERE seq = ?",
            WITHDRAWN_USER_SEQ
        )
        insertReceivedNote(senderUserSeq = BLOCKED_USER_SEQ)
        insertSentNote(recipientUserSeq = BLOCKED_USER_SEQ)
        val trashedNoteSeq = insertReceivedNote(senderUserSeq = WITHDRAWN_USER_SEQ)
        jdbcTemplate.update(
            "UPDATE note SET recipient_trashed_at = NOW() WHERE seq = ?",
            trashedNoteSeq
        )
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = "mine000001",
            userSeq = USER_SEQ,
            deleted = false
        )
        insertPostIt(
            postItId = "postit0001",
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = null
        )
        updatePostItHidden(postItId = "postit0001")
        insertPostIt(
            postItId = "postit0003",
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = BLOCKED_USER_SEQ
        )
        val groupRollingPaperSeq = insertRollingPaper(
            rollingPaperId = "group00001",
            userSeq = USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = "group00001")
        insertPostIt(
            postItId = "postit0002",
            rollingPaperSeq = groupRollingPaperSeq,
            authorUserSeq = null
        )

        val userStats = userQueryService.findUserStats(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(0L, userStats.receivedNoteCount) },
            { assertEquals(0L, userStats.sentNoteCount) },
            { assertEquals(0L, userStats.friendCount) },
            { assertEquals(0L, userStats.postItCount) },
            { assertEquals(2L, userStats.rollingPaperCount) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 롤링 페이퍼와 참여만 한 롤링 페이퍼는 내가 만든 롤링 페이퍼 개수에서 제외한다.")
    fun ownedRollingPaperCountStatsTest() {
        insertRollingPaper(
            rollingPaperId = "mine000001",
            userSeq = USER_SEQ,
            deleted = false
        )
        insertRollingPaper(
            rollingPaperId = "deleted001",
            userSeq = USER_SEQ,
            deleted = true
        )
        val groupRollingPaperSeq = insertRollingPaper(
            rollingPaperId = "group00001",
            userSeq = FRIEND_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = "group00001")
        insertRollingPaperMember(
            rollingPaperSeq = groupRollingPaperSeq,
            userSeq = USER_SEQ
        )

        val userStats = userQueryService.findUserStats(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertEquals(1L, userStats.rollingPaperCount)
    }

    @Test
    @DisplayName(value = "쪽지, 친구, 포스트잇이 없으면 모든 개수가 0이다.")
    fun emptyStatsTest() {
        val userStats = userQueryService.findUserStats(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(0L, userStats.receivedNoteCount) },
            { assertEquals(0L, userStats.sentNoteCount) },
            { assertEquals(0L, userStats.friendCount) },
            { assertEquals(0L, userStats.postItCount) },
            { assertEquals(0L, userStats.rollingPaperCount) }
        )
    }

    @Test
    @DisplayName(value = "존재하지 않는 사용자의 통계를 조회하면 모든 개수가 0이다.")
    fun absentUserStatsTest() {
        val userStats = userQueryService.findUserStats(tlUser = createThanksLetterUser(userSeq = ABSENT_USER_SEQ))

        assertAll(
            { assertEquals(0L, userStats.receivedNoteCount) },
            { assertEquals(0L, userStats.sentNoteCount) },
            { assertEquals(0L, userStats.friendCount) },
            { assertEquals(0L, userStats.postItCount) },
            { assertEquals(0L, userStats.rollingPaperCount) }
        )
    }

    private fun insertReceivedNote(senderUserSeq: Long): Long {
        return insertNote(
            senderUserSeq = senderUserSeq,
            recipientUserSeq = USER_SEQ,
            content = "고마워",
            createdAt = CREATED_AT,
            readAt = null
        )
    }

    private fun insertSentNote(recipientUserSeq: Long): Long {
        return insertNote(
            senderUserSeq = USER_SEQ,
            recipientUserSeq = recipientUserSeq,
            content = "고마워",
            createdAt = CREATED_AT,
            readAt = null
        )
    }

    @Test
    @DisplayName(value = "UID로 사용자를 조회하면 회원 번호와 닉네임을 응답한다.")
    fun userByUidFindTest() {
        insertUserWithUid(userSeq = FRIEND_USER_SEQ, uid = UID)

        val user = userQueryService.findUserByUid(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            uid = UID
        )

        assertAll(
            { assertEquals(FRIEND_USER_SEQ, user.userSeq) },
            { assertEquals(SEARCHED_NICKNAME, user.nickname) }
        )
    }

    @Test
    @DisplayName(value = "UID를 소문자로 입력해도 사용자를 조회한다.")
    fun lowercaseUidFindTest() {
        insertUserWithUid(userSeq = FRIEND_USER_SEQ, uid = UID)

        val user = userQueryService.findUserByUid(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            uid = UID.lowercase()
        )

        assertEquals(FRIEND_USER_SEQ, user.userSeq)
    }

    @Test
    @DisplayName(value = "UID에 해당하는 사용자가 없으면 UserNotFoundException이 발생한다.")
    fun missingUidRejectionTest() {
        val exception = assertThrows<UserTypeException> {
            userQueryService.findUserByUid(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                uid = UID
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "UID에 해당하는 사용자가 탈퇴했으면 UserNotFoundException이 발생한다.")
    fun withdrawnUidRejectionTest() {
        insertUserWithUid(userSeq = WITHDRAWN_USER_SEQ, uid = UID)
        jdbcTemplate.update(
            "UPDATE user SET deleted = TRUE WHERE seq = ?",
            WITHDRAWN_USER_SEQ
        )

        val exception = assertThrows<UserTypeException> {
            userQueryService.findUserByUid(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                uid = UID
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "UID에 해당하는 사용자가 나를 차단했으면 UserNotFoundException이 발생한다.")
    fun blockedByUidUserRejectionTest() {
        insertUserWithUid(userSeq = BLOCKED_USER_SEQ, uid = UID)
        insertUserBlock(
            blockerUserSeq = BLOCKED_USER_SEQ,
            blockedUserSeq = USER_SEQ
        )

        val exception = assertThrows<UserTypeException> {
            userQueryService.findUserByUid(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                uid = UID
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "직접 등록한 사진이 없는 사용자의 미리보기를 조회하면 닉네임과 카카오 프로필 사진 주소를 응답한다.")
    fun kakaoProfileImageUserPreviewTest() {
        jdbcTemplate.update(
            "UPDATE user_social_account SET profile_image_url = ? WHERE user_seq = ?",
            PROFILE_IMAGE_URL,
            USER_SEQ
        )

        val userPreview = userQueryService.findUserPreviewByUserSeq(userSeq = USER_SEQ)

        assertAll(
            { assertEquals(NICKNAME, userPreview.nickname) },
            { assertEquals(PROFILE_IMAGE_URL, userPreview.profileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "직접 등록한 사진이 있는 사용자의 미리보기를 조회하면 카카오 프로필 사진 대신 등록한 사진의 열람 주소를 응답한다.")
    fun uploadedProfileImageUserPreviewTest() {
        jdbcTemplate.update(
            "UPDATE user_social_account SET profile_image_url = ? WHERE user_seq = ?",
            PROFILE_IMAGE_URL,
            USER_SEQ
        )
        insertImage(
            imageType = USER_PROFILE.name,
            targetSeq = USER_SEQ,
            fileId = PROFILE_IMAGE_FILE_ID
        )

        val userPreview = userQueryService.findUserPreviewByUserSeq(userSeq = USER_SEQ)

        assertAll(
            { assertEquals(NICKNAME, userPreview.nickname) },
            { assertTrue(userPreview.profileImageUrl!!.contains("notes/$PROFILE_IMAGE_FILE_ID.png")) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 미리보기를 조회하면 닉네임과 프로필 사진 주소는 null이다.")
    fun withdrawnUserPreviewTest() {
        jdbcTemplate.update(
            "UPDATE user_social_account SET profile_image_url = ? WHERE user_seq = ?",
            PROFILE_IMAGE_URL,
            USER_SEQ
        )
        updateUserDeleted(userSeq = USER_SEQ)

        val userPreview = userQueryService.findUserPreviewByUserSeq(userSeq = USER_SEQ)

        assertAll(
            { assertNull(userPreview.nickname) },
            { assertNull(userPreview.profileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "없는 사용자의 미리보기를 조회하면 닉네임과 프로필 사진 주소는 null이다.")
    fun absentUserPreviewTest() {
        val userPreview = userQueryService.findUserPreviewByUserSeq(userSeq = ABSENT_USER_SEQ)

        assertAll(
            { assertNull(userPreview.nickname) },
            { assertNull(userPreview.profileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "차단한 사용자의 익명 포스트잇은 작성자를 알 수 없도록 개수에 포함한다.")
    fun blockedAnonymousPostItStatsTest() {
        insertUserBlock(
            blockerUserSeq = USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = "mine000001",
            userSeq = USER_SEQ,
            deleted = false
        )
        insertPostIt(
            postItId = "postit0001",
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = BLOCKED_USER_SEQ
        )
        jdbcTemplate.update(
            "UPDATE rolling_paper_post_it SET author_name = '익명' WHERE id = ?",
            "postit0001"
        )

        val userStats = userQueryService.findUserStats(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertEquals(1L, userStats.postItCount)
    }

    private fun insertUserWithUid(
        userSeq: Long,
        uid: String
    ) {
        insertUserSocialAccount(
            userSeq = userSeq,
            nickname = SEARCHED_NICKNAME
        )
        jdbcTemplate.update(
            "UPDATE user SET uid = ? WHERE seq = ?",
            uid,
            userSeq
        )
    }

    @Test
    @DisplayName(value = "내 정보를 조회하면 상태 메시지와 가입 시각을 응답한다.")
    fun statusMessageAndJoinedAtTest() {
        updateUserStatusMessage(
            userSeq = USER_SEQ,
            statusMessage = "요즘 감사한 일이 많아요"
        )
        jdbcTemplate.update(
            "UPDATE user SET created_at = ? WHERE seq = ?",
            CREATED_AT,
            USER_SEQ
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals("요즘 감사한 일이 많아요", userProfile.statusMessage) },
            { assertEquals(CREATED_AT, userProfile.joinedAt) }
        )
    }

    @Test
    @DisplayName(value = "내 정보를 조회하면 롤링 페이퍼 안내 확인 여부를 응답한다.")
    fun paperGuideSeenTest() {
        updateUserPaperGuideSeen(userSeq = USER_SEQ)

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertTrue(userProfile.paperWelcomeSeen) },
            { assertTrue(userProfile.paperCoachSeen) }
        )
    }
}
