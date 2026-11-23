package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.GROUP
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.PERSONAL
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 생성 통합 테스트")
internal class RollingPaperFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val EXISTING_ROLLING_PAPER_ID = "rpAbc12345"
        private const val TITLE = "생일 축하해"
        private const val DESCRIPTION = "고마운 마음을 남겨 주세요"
        private const val PASSWORD = "1234"
        private val ID_PATTERN = Regex(pattern = "^[A-Za-z0-9]{10}$")
        private val SHARE_TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{32}$")
    }

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Test
    @DisplayName(value = "내 롤링 페이퍼를 생성하면 공유 링크가 공개 상태로 저장된다.")
    fun personalRollingPaperCreateTest() {
        val rollingPaperId = rollingPaperFacade.createRollingPaper(
            command = RollingPaperCreateCommand(
                userSeq = OWNER_USER_SEQ,
                paperType = PERSONAL,
                title = TITLE,
                description = DESCRIPTION,
                backgroundColor = CREAM,
                backgroundPattern = DOTS,
                password = null
            )
        )

        val rollingPaper = findRollingPaperRow(rollingPaperId = rollingPaperId)
        assertAll(
            { assertTrue(ID_PATTERN.matches(input = rollingPaperId)) },
            { assertEquals(OWNER_USER_SEQ, rollingPaper["user_seq"]) },
            { assertEquals(PERSONAL.name, rollingPaper["paper_type"]) },
            { assertEquals(TITLE, rollingPaper["title"]) },
            { assertEquals(DESCRIPTION, rollingPaper["description"]) },
            { assertEquals("OPEN", rollingPaper["link_status"]) },
            { assertTrue(SHARE_TOKEN_PATTERN.matches(input = rollingPaper["share_token"] as String)) },
            { assertNull(rollingPaper["password_hash"]) },
            { assertTrue(findMemberUserSeqs(rollingPaperSeq = rollingPaper["seq"] as Long).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼를 생성하면 생성자가 멤버로 저장된다.")
    fun groupRollingPaperCreateMemberTest() {
        val rollingPaperId = rollingPaperFacade.createRollingPaper(
            command = createCommand(
                paperType = GROUP,
                password = null
            )
        )

        val rollingPaper = findRollingPaperRow(rollingPaperId = rollingPaperId)
        assertAll(
            { assertEquals(GROUP.name, rollingPaper["paper_type"]) },
            { assertNull(rollingPaper["password_hash"]) },
            { assertEquals(listOf(OWNER_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaper["seq"] as Long)) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 설정한 함께 쓰기 롤링 페이퍼를 생성하면 비밀번호 해시가 저장된다.")
    fun groupRollingPaperPasswordHashTest() {
        val rollingPaperId = rollingPaperFacade.createRollingPaper(
            command = createCommand(
                paperType = GROUP,
                password = PASSWORD
            )
        )

        val passwordHash = findRollingPaperRow(rollingPaperId = rollingPaperId)["password_hash"] as String
        assertAll(
            { assertTrue(passwordHash != PASSWORD) },
            { assertTrue(passwordEncoder.matches(PASSWORD, passwordHash)) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼는 여러 장 생성할 수 있다.")
    fun multipleGroupRollingPaperCreateTest() {
        repeat(times = 3) {
            rollingPaperFacade.createRollingPaper(
                command = createCommand(
                    paperType = GROUP,
                    password = null
                )
            )
        }

        assertEquals(3, countRollingPapersByUserSeq(userSeq = OWNER_USER_SEQ))
    }

    @Test
    @DisplayName(value = "내 롤링 페이퍼가 이미 있으면 RollingPaperTypeException이 발생한다.")
    fun duplicatePersonalRollingPaperCreateTest() {
        insertRollingPaper(
            rollingPaperId = EXISTING_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperFacade.createRollingPaper(
                command = createCommand(
                    paperType = PERSONAL,
                    password = null
                )
            )
        }

        assertAll(
            { assertEquals(PERSONAL_ROLLING_PAPER_ALREADY_EXISTS, exception.codeAndMessage) },
            { assertEquals(1, countRollingPapersByUserSeq(userSeq = OWNER_USER_SEQ)) }
        )
    }

    private fun createCommand(
        paperType: RollingPaperType,
        password: String?
    ): RollingPaperCreateCommand {
        return RollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = paperType,
            title = TITLE,
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = password
        )
    }
}
