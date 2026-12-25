package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNotePasswordFailureCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_LOCKED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 비회원 쪽지 미리보기 통합 테스트")
internal class GuestNoteQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val SENDER_NICKNAME = "지민"
        private const val SENDER_PROFILE_IMAGE_URL = "https://image.example.com/sender.jpg"
        private const val UNKNOWN_LINK_TOKEN = "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz"
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val PREVIEWED_AT: Instant = SENT_AT.plusSeconds(3_600)
    }

    @Autowired
    private lateinit var guestNoteQueryService: GuestNoteQueryUseCase

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = SENDER_USER_SEQ,
            nickname = SENDER_NICKNAME
        )
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$SENDER_USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = SENDER_PROFILE_IMAGE_URL,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val socialProfileUpdateCommand = SocialProfileUpdateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile
        )
        userCommandService.updateSocialProfile(command = socialProfileUpdateCommand)
    }

    @Test
    @DisplayName(value = "링크 토큰으로 미리보기를 조회하면 보낸 사람의 닉네임과 프로필 사진 주소를 응답한다.")
    fun guestNotePreviewTest() {
        val sent = sendGuestNote()

        val preview = guestNoteQueryService.findGuestNotePreviewByLinkToken(
            linkToken = sent.linkToken,
            now = PREVIEWED_AT
        )

        assertAll(
            { assertEquals(SENDER_NICKNAME, preview.senderNickname) },
            { assertEquals(SENDER_PROFILE_IMAGE_URL, preview.senderProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 여러 번 틀려 잠긴 쪽지도 미리보기는 응답한다.")
    fun lockedGuestNotePreviewTest() {
        val sent = sendGuestNote()
        val command = GuestNotePasswordFailureCommand(
            guestNoteSeq = sent.guestNoteSeq,
            failedAt = SENT_AT.plusSeconds(3_000)
        )
        repeat(times = MAX_FAILED_ATTEMPTS) { guestNoteCommandService.recordGuestNotePasswordFailure(command = command) }

        val preview = guestNoteQueryService.findGuestNotePreviewByLinkToken(
            linkToken = sent.linkToken,
            now = PREVIEWED_AT
        )

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteQueryService.findOpenableGuestNoteByLinkToken(
                linkToken = sent.linkToken,
                now = PREVIEWED_AT
            )
        }
        assertAll(
            { assertEquals(GUEST_NOTE_LOCKED, exception.codeAndMessage) },
            { assertEquals(SENDER_NICKNAME, preview.senderNickname) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 탈퇴한 쪽지의 미리보기를 조회하면 닉네임과 프로필 사진 주소는 null이다.")
    fun withdrawnSenderGuestNotePreviewTest() {
        val sent = sendGuestNote()
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ))

        val preview = guestNoteQueryService.findGuestNotePreviewByLinkToken(
            linkToken = sent.linkToken,
            now = PREVIEWED_AT
        )

        assertAll(
            { assertNull(preview.senderNickname) },
            { assertNull(preview.senderProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "없는 링크 토큰으로 미리보기를 조회하면 GuestNoteTypeException이 발생한다.")
    fun unknownGuestNotePreviewRejectionTest() {
        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteQueryService.findGuestNotePreviewByLinkToken(
                linkToken = UNKNOWN_LINK_TOKEN,
                now = PREVIEWED_AT
            )
        }

        assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "열람 기간이 지난 쪽지의 미리보기를 조회하면 GuestNoteTypeException이 발생한다.")
    fun expiredGuestNotePreviewRejectionTest() {
        val sent = sendGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteQueryService.findGuestNotePreviewByLinkToken(
                linkToken = sent.linkToken,
                now = sent.expiresAt
            )
        }

        assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 쪽지의 미리보기를 조회하면 GuestNoteTypeException이 발생한다.")
    fun deletedGuestNotePreviewRejectionTest() {
        val sent = sendGuestNote()
        guestNoteCommandService.deleteSentGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            guestNoteSeq = sent.guestNoteSeq
        )

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteQueryService.findGuestNotePreviewByLinkToken(
                linkToken = sent.linkToken,
                now = PREVIEWED_AT
            )
        }

        assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    private fun sendGuestNote(): GuestNoteSendResultDto {
        val command = GuestNoteSendCommand(
            content = "늘 도와줘서 고마워",
            signature = SENDER_NICKNAME,
            password = "pass1234",
            fileIds = emptyList(),
            sentAt = SENT_AT
        )
        return guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
    }
}
