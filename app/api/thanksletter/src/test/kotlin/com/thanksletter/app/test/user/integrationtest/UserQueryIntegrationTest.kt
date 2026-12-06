package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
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
        private const val NICKNAME = "지민"
        private const val PROFILE_IMAGE_URL = "https://image.example.com/profile.jpg"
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
    @DisplayName(value = "내 정보를 조회하면 닉네임, 프로필 사진 주소, 설정 값을 응답한다.")
    fun userProfileFindTest() {
        jdbcTemplate.update(
            "UPDATE user_social_account SET profile_image_url = ? WHERE user_seq = ?",
            PROFILE_IMAGE_URL,
            USER_SEQ
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(USER_SEQ, userProfile.userSeq) },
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
}
