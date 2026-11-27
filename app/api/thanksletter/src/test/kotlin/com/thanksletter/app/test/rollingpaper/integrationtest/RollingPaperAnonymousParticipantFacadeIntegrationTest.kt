package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperAnonymousJoinCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperAnonymousParticipantFacade
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import java.security.MessageDigest
import java.util.HexFormat
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 비회원 참여 통합 테스트")
internal class RollingPaperAnonymousParticipantFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val PASSWORD = "1234"
        private const val WRONG_PASSWORD = "9999"
        private const val CLIENT_IP = "203.0.113.10"
        private const val PASSWORD_ATTEMPT_LIMIT = 5
        private val ANONYMOUS_KEY_PATTERN = Regex(pattern = "^[A-Za-z0-9]{43}$")
    }

    @Autowired
    private lateinit var rollingPaperAnonymousParticipantFacade: RollingPaperAnonymousParticipantFacade

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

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
    @DisplayName(value = "나에게 받기에 비밀번호 없이 참여하면 익명 키가 발급되고 키의 해시가 저장된다.")
    fun personalAnonymousJoinTest() {
        val anonymousKey = rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
            command = createJoinCommand(
                anonymousKey = null,
                password = null
            )
        )

        assertAll(
            { assertTrue(ANONYMOUS_KEY_PATTERN.matches(input = anonymousKey)) },
            { assertEquals(listOf(hash(anonymousKey = anonymousKey)), findAnonymousKeyHashes(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "같은 익명 키로 다시 참여하면 같은 키를 응답하고 참여 기록은 하나만 남는다.")
    fun repeatedAnonymousJoinTest() {
        val anonymousKey = rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
            command = createJoinCommand(
                anonymousKey = null,
                password = null
            )
        )

        val rejoinedAnonymousKey = rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
            command = createJoinCommand(
                anonymousKey = anonymousKey,
                password = null
            )
        )

        assertAll(
            { assertEquals(anonymousKey, rejoinedAnonymousKey) },
            { assertEquals(1, findAnonymousKeyHashes(rollingPaperSeq = rollingPaperSeq).size) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 나에게 받기에 참여하면 RollingPaperTypeException이 발생한다.")
    fun closedPersonalAnonymousJoinTest() {
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
                command = createJoinCommand(
                    anonymousKey = null,
                    password = null
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기에 올바른 비밀번호로 참여하면 참여 기록이 저장된다.")
    fun groupAnonymousJoinTest() {
        updateGroupPassword()

        val anonymousKey = rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
            command = createJoinCommand(
                anonymousKey = null,
                password = PASSWORD
            )
        )

        assertEquals(listOf(hash(anonymousKey = anonymousKey)), findAnonymousKeyHashes(rollingPaperSeq = rollingPaperSeq))
    }

    @Test
    @DisplayName(value = "함께 쓰기에 틀린 비밀번호로 참여하면 CommonException이 발생하고 참여 기록은 저장되지 않는다.")
    fun wrongPasswordAnonymousJoinTest() {
        updateGroupPassword()

        val exception = assertThrows<CommonException> {
            rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
                command = createJoinCommand(
                    anonymousKey = null,
                    password = WRONG_PASSWORD
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(findAnonymousKeyHashes(rollingPaperSeq = rollingPaperSeq).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "같은 IP가 비밀번호를 5번 확인한 뒤에는 올바른 비밀번호로도 참여할 수 없다.")
    fun passwordAttemptExceededAnonymousJoinTest() {
        updateGroupPassword()
        repeat(times = PASSWORD_ATTEMPT_LIMIT) {
            assertThrows<CommonException> {
                rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
                    command = createJoinCommand(
                        anonymousKey = null,
                        password = WRONG_PASSWORD
                    )
                )
            }
        }

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
                command = createJoinCommand(
                    anonymousKey = null,
                    password = PASSWORD
                )
            )
        }

        assertEquals(ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "비밀번호가 없는 함께 쓰기에 참여하면 CommonException이 발생한다.")
    fun noPasswordGroupAnonymousJoinTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<CommonException> {
            rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
                command = createJoinCommand(
                    anonymousKey = null,
                    password = PASSWORD
                )
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 참여한 익명 키는 비밀번호 없이 다시 참여할 수 있다.")
    fun participatedAnonymousKeyRejoinTest() {
        updateGroupPassword()
        val anonymousKey = rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
            command = createJoinCommand(
                anonymousKey = null,
                password = PASSWORD
            )
        )

        val rejoinedAnonymousKey = rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(
            command = createJoinCommand(
                anonymousKey = anonymousKey,
                password = null
            )
        )

        assertEquals(anonymousKey, rejoinedAnonymousKey)
    }

    private fun updateGroupPassword() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        updateRollingPaperPasswordHash(
            rollingPaperId = ROLLING_PAPER_ID,
            passwordHash = passwordEncoder.encode(PASSWORD)
        )
    }

    private fun createJoinCommand(
        anonymousKey: String?,
        password: String?
    ): RollingPaperAnonymousJoinCommand {
        return RollingPaperAnonymousJoinCommand(
            rollingPaperId = ROLLING_PAPER_ID,
            anonymousKey = anonymousKey,
            password = password,
            clientIp = CLIENT_IP
        )
    }

    private fun hash(anonymousKey: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(anonymousKey.toByteArray())
        return HexFormat.of().formatHex(digest)
    }
}
