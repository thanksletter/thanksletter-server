package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperUpdateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 수정 통합 테스트")
internal class RollingPaperCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val MISSING_ROLLING_PAPER_ID = "zZ9yY8xX7w"
        private const val UPDATED_TITLE = "개발팀 송년회"
        private const val UPDATED_DESCRIPTION = "한 해 고마웠어요"
    }

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Test
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 수정하면 제목, 설명, 배경이 변경된다.")
    fun ownerRollingPaperUpdateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        rollingPaperCommandService.updateRollingPaper(
            command = createCommand(
                userSeq = OWNER_USER_SEQ,
                rollingPaperId = ROLLING_PAPER_ID
            )
        )

        val rollingPaper = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)
        assertAll(
            { assertEquals(UPDATED_TITLE, rollingPaper["title"]) },
            { assertEquals(UPDATED_DESCRIPTION, rollingPaper["description"]) },
            { assertEquals(MINT.name, rollingPaper["background_color"]) },
            { assertEquals(GRID.name, rollingPaper["background_pattern"]) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 수정하면 CommonException이 발생한다.")
    fun forbiddenRollingPaperUpdateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<CommonException> {
            rollingPaperCommandService.updateRollingPaper(
                command = createCommand(
                    userSeq = OTHER_USER_SEQ,
                    rollingPaperId = ROLLING_PAPER_ID
                )
            )
        }

        val rollingPaper = findRollingPaperRow(rollingPaperId = ROLLING_PAPER_ID)
        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CREAM.name, rollingPaper["background_color"]) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼를 수정하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperUpdateTest() {
        insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaper(
                command = createCommand(
                    userSeq = OWNER_USER_SEQ,
                    rollingPaperId = ROLLING_PAPER_ID
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 수정하면 RollingPaperTypeException이 발생한다.")
    fun missingRollingPaperUpdateTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperCommandService.updateRollingPaper(
                command = createCommand(
                    userSeq = OWNER_USER_SEQ,
                    rollingPaperId = MISSING_ROLLING_PAPER_ID
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    private fun createCommand(
        userSeq: Long,
        rollingPaperId: String
    ): RollingPaperUpdateCommand {
        return RollingPaperUpdateCommand(
            userSeq = userSeq,
            rollingPaperId = rollingPaperId,
            title = UPDATED_TITLE,
            description = UPDATED_DESCRIPTION,
            backgroundColor = MINT,
            backgroundPattern = GRID
        )
    }
}
