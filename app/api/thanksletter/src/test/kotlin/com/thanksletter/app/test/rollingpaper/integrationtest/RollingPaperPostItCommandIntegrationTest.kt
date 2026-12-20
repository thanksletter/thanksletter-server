package com.thanksletter.app.test.rollingpaper.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItLayoutUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItReportCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_ALREADY_REPORTED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.domain.rollingpaper.RollingPaperPostIt.Companion.RESTORABLE_DURATION
import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportReason.ABUSE
import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportStatus.RECEIVED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.BLUE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.TEXT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.S
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 포스트잇 작성, 수정, 삭제, 복구, 신고 통합 테스트")
internal class RollingPaperPostItCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val AUTHOR_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val SHARE_TOKEN = "rpAbc12345xxxxxxxxxxxxxxxxxxxxxx"
        private const val DELETED_ROLLING_PAPER_ID = "rpDel12345"
        private const val POST_IT_ID = "aB3xK9pQ2m"
        private const val MISSING_POST_IT_ID = "zZ9yY8xX7w"
        private const val CONCURRENT_REQUEST_COUNT = 5
        private val DELETED_AT: Instant = Instant.parse("2026-11-23T12:00:00.123456Z")
        private const val NICKNAME = "지민"
        private const val INPUT_AUTHOR_NAME = "민서"
        private const val CONTENT = "올해도 고마웠어"
        private const val CONTENT_BEFORE_UPDATE = "고마워"
        private const val UPDATED_CONTENT = "내년에도 잘 부탁해"
        private const val REPORT_DETAIL = "욕설이 포함되어 있습니다."
        private val POST_IT_ID_PATTERN = Regex(pattern = "^[A-Za-z0-9]{10}$")
        private const val REISSUED_SHARE_TOKEN = "rpAbc12345yyyyyyyyyyyyyyyyyyyyyy"
        private const val ROLLING_PAPER_LOCK_KEY_PREFIX = "lock:rolling-paper-write:"
        private const val LOCK_HOLD_MILLIS = 500L
        private const val LOCK_WAIT_SECONDS = 5L
    }

    @Autowired
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var redissonClient: RedissonClient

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
    @DisplayName(value = "이름을 입력하지 않고 포스트잇을 작성하면 카카오 닉네임이 작성자 이름으로 저장된다.")
    fun nicknamePostItCreateTest() {
        insertUserSocialAccount(
            userSeq = AUTHOR_USER_SEQ,
            nickname = NICKNAME
        )

        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = createSharedPostItCreateCommand(
                anonymous = false,
                authorName = null
            )
        )

        val postIt = findPostItRow(postItId = postItId)
        assertAll(
            { assertTrue(POST_IT_ID_PATTERN.matches(input = postItId)) },
            { assertEquals(rollingPaperSeq, postIt["rolling_paper_seq"]) },
            { assertEquals(AUTHOR_USER_SEQ, postIt["author_user_seq"]) },
            { assertNull(postIt["anonymous_key_hash"]) },
            { assertEquals(NICKNAME, postIt["author_name"]) },
            { assertEquals(CONTENT, postIt["content"]) },
            { assertEquals(PINK.name, postIt["color_code"]) },
            { assertEquals(NOTE.name, postIt["display_style"]) },
            { assertEquals(L.name, postIt["text_size"]) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 나에게 받기에 포스트잇을 작성하면 멤버로 등록되고, 나간 뒤 다시 작성하면 다시 멤버가 된다.")
    fun personalRollingPaperMemberPostItCreateTest() {
        insertUserSocialAccount(
            userSeq = AUTHOR_USER_SEQ,
            nickname = NICKNAME
        )

        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = createSharedPostItCreateCommand(
                anonymous = false,
                authorName = null
            )
        )
        val joinedMemberUserSeqs = findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = createSharedPostItCreateCommand(
                anonymous = false,
                authorName = null
            )
        )

        assertAll(
            { assertEquals(listOf(AUTHOR_USER_SEQ), joinedMemberUserSeqs) },
            { assertEquals(listOf(AUTHOR_USER_SEQ), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq)) }
        )
    }

    @Test
    @DisplayName(value = "자신의 나에게 받기에 포스트잇을 작성하면 멤버로 등록되지 않는다.")
    fun ownerPersonalRollingPaperPostItCreateTest() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = NICKNAME
        )

        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = createSharedPostItCreateCommand(
                anonymous = false,
                authorName = null
            )
        )

        assertEquals(emptyList<Long>(), findMemberUserSeqs(rollingPaperSeq = rollingPaperSeq))
    }

    @Test
    @DisplayName(value = "이름을 입력해 포스트잇을 작성하면 입력한 이름이 작성자 이름으로 저장된다.")
    fun inputAuthorNamePostItCreateTest() {
        insertUserSocialAccount(
            userSeq = AUTHOR_USER_SEQ,
            nickname = NICKNAME
        )

        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = createSharedPostItCreateCommand(
                anonymous = false,
                authorName = INPUT_AUTHOR_NAME
            )
        )

        assertEquals(INPUT_AUTHOR_NAME, findPostItRow(postItId = postItId)["author_name"])
    }

    @Test
    @DisplayName(value = "익명으로 포스트잇을 작성하면 작성자 이름은 익명으로 저장되고 작성한 사용자는 남는다.")
    fun anonymousPostItCreateTest() {
        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = createSharedPostItCreateCommand(
                anonymous = true,
                authorName = INPUT_AUTHOR_NAME
            )
        )

        val postIt = findPostItRow(postItId = postItId)
        assertAll(
            { assertEquals("익명", postIt["author_name"]) },
            { assertEquals(AUTHOR_USER_SEQ, postIt["author_user_seq"]) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 포스트잇을 작성하면 CommonException이 발생한다.")
    fun nonMemberPostItCreateTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItCreateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 포스트잇을 작성할 수 있다.")
    fun memberPostItCreateTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )

        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = createPostItCreateCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                anonymous = false,
                authorName = INPUT_AUTHOR_NAME
            )
        )

        assertEquals(AUTHOR_USER_SEQ, findPostItRow(postItId = postItId)["author_user_seq"])
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 나에게 받기에 주인이 아닌 사용자가 공유 링크로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun closedRollingPaperPostItCreateTest() {
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                command = createSharedPostItCreateCommand(
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기에 참여하지 않은 사용자가 아이디로 포스트잇을 작성하면 CommonException이 발생한다.")
    fun nonMemberPersonalPostItCreateByRollingPaperIdTest() {
        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItCreateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "다른 사용자의 나에게 받기에 참여한 멤버는 아이디로 포스트잇을 작성할 수 있다.")
    fun memberPersonalPostItCreateByRollingPaperIdTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )

        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = createPostItCreateCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                anonymous = false,
                authorName = INPUT_AUTHOR_NAME
            )
        )

        assertEquals(AUTHOR_USER_SEQ, findPostItRow(postItId = postItId)["author_user_seq"])
    }

    @Test
    @DisplayName(value = "나에게 받기에서 나간 사용자가 아이디로 포스트잇을 작성하면 CommonException이 발생한다.")
    fun leftMemberPersonalPostItCreateByRollingPaperIdTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItCreateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지한 나에게 받기에 참여한 멤버가 아이디로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun closedPersonalPostItCreateByRollingPaperIdTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItCreateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인이 차단한 멤버가 아이디로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun blockedMemberPersonalPostItCreateByRollingPaperIdTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        insertUserBlock(
            blockerUserSeq = OWNER_USER_SEQ,
            blockedUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItCreateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나에게 받기 주인을 차단한 멤버가 아이디로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun blockingMemberPersonalPostItCreateByRollingPaperIdTest() {
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        insertUserBlock(
            blockerUserSeq = AUTHOR_USER_SEQ,
            blockedUserSeq = OWNER_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItCreateCommand(
                    rollingPaperId = ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 공유 링크로 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun missingShareTokenPostItCreateTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                command = createSharedPostItCreateCommand(
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                ).copy(shareToken = "z".repeat(n = 32))
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "닉네임이 10자보다 긴 사용자가 이름 없이 포스트잇을 작성하면 닉네임의 앞 10자가 작성자 이름으로 저장된다.")
    fun longNicknamePostItCreateTest() {
        insertUserSocialAccount(
            userSeq = AUTHOR_USER_SEQ,
            nickname = "가나다라마바사아자😀카타"
        )

        val postItId = rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            rollingPaperId = ROLLING_PAPER_ID,
            command = createSharedPostItCreateCommand(
                anonymous = false,
                authorName = null
            )
        )

        assertEquals("가나다라마바사아자😀", findPostItRow(postItId = postItId)["author_name"])
    }

    @Test
    @DisplayName(value = "닉네임이 공백인 사용자가 이름 없이 포스트잇을 작성하면 CommonException이 발생한다.")
    fun blankNicknamePostItCreateTest() {
        insertUserSocialAccount(
            userSeq = AUTHOR_USER_SEQ,
            nickname = " "
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                rollingPaperId = ROLLING_PAPER_ID,
                command = createSharedPostItCreateCommand(
                    anonymous = false,
                    authorName = null
                )
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "공유 링크를 공개 중지해도 나에게 받기 주인은 포스트잇을 작성할 수 있다.")
    fun closedRollingPaperOwnerPostItCreateTest() {
        updateRollingPaperLinkClosed(rollingPaperId = ROLLING_PAPER_ID)

        val postItId = rollingPaperPostItCommandService.createRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = createPostItCreateCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                anonymous = false,
                authorName = INPUT_AUTHOR_NAME
            )
        )

        assertEquals(OWNER_USER_SEQ, findPostItRow(postItId = postItId)["author_user_seq"])
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼에 포스트잇을 작성하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItCreateTest() {
        insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.createRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItCreateCommand(
                    rollingPaperId = DELETED_ROLLING_PAPER_ID,
                    anonymous = false,
                    authorName = INPUT_AUTHOR_NAME
                )
            )
        }

        assertEquals(ROLLING_PAPER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "작성자가 포스트잇을 수정하면 내용, 색, 모양, 글자 크기, 크기가 변경된다.")
    fun authorPostItUpdateTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.updateRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = createPostItUpdateCommand()
        )

        val postIt = findPostItRow(postItId = POST_IT_ID)
        assertAll(
            { assertEquals(UPDATED_CONTENT, postIt["content"]) },
            { assertEquals(BLUE.name, postIt["color_code"]) },
            { assertEquals(TEXT.name, postIt["display_style"]) },
            { assertEquals(S.name, postIt["text_size"]) },
            { assertEquals(300, postIt["width"]) },
            { assertEquals(200, postIt["height"]) },
            { assertEquals(100, postIt["position_x"]) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기 주인이 다른 사람의 포스트잇을 수정하면 CommonException이 발생한다.")
    fun ownerPostItUpdateForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createPostItUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CONTENT_BEFORE_UPDATE, findPostItRow(postItId = POST_IT_ID)["content"]) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버는 자신의 포스트잇을 수정할 수 있다.")
    fun memberPostItUpdateTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.updateRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = createPostItUpdateCommand()
        )

        assertEquals(UPDATED_CONTENT, findPostItRow(postItId = POST_IT_ID)["content"])
    }

    @Test
    @DisplayName(value = "함께 쓰기에서 내보낸 작성자가 포스트잇을 수정하면 CommonException이 발생한다.")
    fun removedMemberPostItUpdateTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(CONTENT_BEFORE_UPDATE, findPostItRow(postItId = POST_IT_ID)["content"]) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 포스트잇을 수정하면 RollingPaperTypeException이 발생한다.")
    fun deletedPostItUpdateTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(CONTENT_BEFORE_UPDATE, findPostItRow(postItId = POST_IT_ID)["content"]) }
        )
    }

    @Test
    @DisplayName(value = "관리자가 숨긴 포스트잇을 수정하면 RollingPaperTypeException이 발생한다.")
    fun hiddenPostItUpdateTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItHidden(postItId = POST_IT_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(CONTENT_BEFORE_UPDATE, findPostItRow(postItId = POST_IT_ID)["content"]) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 수정하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItUpdateTest() {
        val deletedRollingPaperSeq = insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = deletedRollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(CONTENT_BEFORE_UPDATE, findPostItRow(postItId = POST_IT_ID)["content"]) }
        )
    }

    @Test
    @DisplayName(value = "작성자가 포스트잇 배치를 변경하면 위치와 회전 각도만 변경된다.")
    fun authorPostItLayoutUpdateTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = createPostItLayoutUpdateCommand()
        )

        val postIt = findPostItRow(postItId = POST_IT_ID)
        assertAll(
            { assertEquals(240, postIt["position_x"]) },
            { assertEquals(160, postIt["position_y"]) },
            { assertEquals(10.toShort(), (postIt["rotation"] as Number).toShort()) },
            { assertEquals(CONTENT_BEFORE_UPDATE, postIt["content"]) }
        )
    }

    @Test
    @DisplayName(value = "나에게 받기 주인은 다른 사람의 포스트잇 배치를 변경할 수 있다.")
    fun ownerPostItLayoutUpdateTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = createPostItLayoutUpdateCommand()
        )

        val postIt = findPostItRow(postItId = POST_IT_ID)
        assertAll(
            { assertEquals(240, postIt["position_x"]) },
            { assertEquals(160, postIt["position_y"]) },
            { assertEquals(10.toShort(), (postIt["rotation"] as Number).toShort()) },
            { assertEquals(CONTENT_BEFORE_UPDATE, postIt["content"]) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기 주인이 다른 사람의 포스트잇 배치를 변경하면 CommonException이 발생한다.")
    fun groupOwnerPostItLayoutUpdateForbiddenTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createPostItLayoutUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(100, findPostItRow(postItId = POST_IT_ID)["position_x"]) }
        )
    }

    @Test
    @DisplayName(value = "함께 쓰기에서 내보낸 작성자가 포스트잇 배치를 변경하면 CommonException이 발생한다.")
    fun removedMemberPostItLayoutUpdateTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        updateRollingPaperMemberDeleted(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = AUTHOR_USER_SEQ
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItLayoutUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(100, findPostItRow(postItId = POST_IT_ID)["position_x"]) }
        )
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇 배치를 변경하면 CommonException이 발생한다.")
    fun otherUserPostItLayoutUpdateForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = createPostItLayoutUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(100, findPostItRow(postItId = POST_IT_ID)["position_x"]) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크 재발급이 롤링 페이퍼 분산 락을 잡고 있으면 이전 공유 링크로 작성한 포스트잇은 락을 기다린 뒤 ROLLING_PAPER_NOT_FOUND 예외가 발생한다.")
    fun sharedPostItCreateWaitsForShareTokenReissueTest() {
        val lock = redissonClient.getLock("$ROLLING_PAPER_LOCK_KEY_PREFIX$ROLLING_PAPER_ID")
        lock.lock()
        val creating = CompletableFuture.supplyAsync {
            runCatching {
                rollingPaperFacade.createSharedRollingPaperPostIt(
                    tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                    command = createSharedPostItCreateCommand(
                        anonymous = true,
                        authorName = null
                    )
                )
            }
        }
        Thread.sleep(LOCK_HOLD_MILLIS)
        val waiting = !creating.isDone
        jdbcTemplate.update(
            "UPDATE rolling_paper SET share_token = ? WHERE id = ?",
            REISSUED_SHARE_TOKEN,
            ROLLING_PAPER_ID
        )
        lock.unlock()

        val failure = creating.get(LOCK_WAIT_SECONDS, SECONDS).exceptionOrNull()
        assertAll(
            { assertTrue(waiting) },
            { assertEquals(ROLLING_PAPER_NOT_FOUND, (failure as RollingPaperTypeException).codeAndMessage) },
            { assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM rolling_paper_post_it", Int::class.java)) }
        )
    }

    @Test
    @DisplayName(value = "같은 포스트잇의 배치를 동시에 변경하면 한 요청의 위치와 회전 각도가 함께 저장된다.")
    fun concurrentPostItLayoutUpdateTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        val commands = listOf(
            RollingPaperPostItLayoutUpdateCommand(
                postItId = POST_IT_ID,
                positionX = 240,
                positionY = 160,
                rotation = 10
            ),
            RollingPaperPostItLayoutUpdateCommand(
                postItId = POST_IT_ID,
                positionX = 100,
                positionY = 200,
                rotation = 0
            )
        )

        val results = ConcurrencyExecutor.run(
            tasks = commands.map { command ->
                {
                    rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                        tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                        command = command
                    )
                }
            }
        )

        val postIt = findPostItRow(postItId = POST_IT_ID)
        val savedLayout = listOf(
            postIt["position_x"],
            postIt["position_y"],
            (postIt["rotation"] as Number).toInt()
        )
        val requestedLayouts = commands.map { listOf(it.positionX, it.positionY, it.rotation.toInt()) }
        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertTrue(requestedLayouts.contains(savedLayout)) }
        )
    }

    @Test
    @DisplayName(value = "관리자가 숨긴 포스트잇의 배치를 변경하면 RollingPaperTypeException이 발생한다.")
    fun hiddenPostItLayoutUpdateTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItHidden(postItId = POST_IT_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = createPostItLayoutUpdateCommand()
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(100, findPostItRow(postItId = POST_IT_ID)["position_x"]) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇을 신고하면 접수 상태로 신고 사유와 상세 내용이 저장된다.")
    fun postItReportTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = createPostItReportCommand()
        )

        val reports = findPostItReportRows(postItId = POST_IT_ID)
        assertAll(
            { assertEquals(1, reports.size) },
            { assertEquals(OWNER_USER_SEQ, reports.first()["reporter_user_seq"]) },
            { assertEquals(RECEIVED.name, reports.first()["status"]) },
            { assertEquals(ABUSE.name, reports.first()["reason_code"]) },
            { assertEquals(REPORT_DETAIL, reports.first()["detail"]) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 같은 포스트잇을 다시 신고하면 RollingPaperTypeException이 발생한다.")
    fun duplicatePostItReportTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = createPostItReportCommand()
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createPostItReportCommand()
            )
        }

        assertAll(
            { assertEquals(POST_IT_ALREADY_REPORTED, exception.codeAndMessage) },
            { assertEquals(1, findPostItReportRows(postItId = POST_IT_ID).size) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 같은 포스트잇을 동시에 신고하면 신고는 한 번만 저장된다.")
    fun concurrentPostItReportTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                {
                    rollingPaperPostItCommandService.reportRollingPaperPostIt(
                        tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                        command = createPostItReportCommand()
                    )
                }
            }
        )

        val failures = results.mapNotNull { it.exceptionOrNull() as? RollingPaperTypeException }
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertTrue(failures.all { it.codeAndMessage == POST_IT_ALREADY_REPORTED }) },
            { assertEquals(CONCURRENT_REQUEST_COUNT - 1, failures.size) },
            { assertEquals(1, findPostItReportRows(postItId = POST_IT_ID).size) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자는 이미 신고된 포스트잇을 신고할 수 있다.")
    fun otherUserPostItReportTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = createPostItReportCommand()
        )

        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = createPostItReportCommand()
        )

        assertEquals(2, findPostItReportRows(postItId = POST_IT_ID).size)
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 포스트잇을 신고하면 CommonException이 발생한다.")
    fun nonMemberPostItReportTest() {
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = createPostItReportCommand()
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(0, findPostItReportRows(postItId = POST_IT_ID).size) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 포스트잇을 신고하면 RollingPaperTypeException이 발생한다.")
    fun deletedPostItReportTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createPostItReportCommand()
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(0, findPostItReportRows(postItId = POST_IT_ID).size) }
        )
    }

    @Test
    @DisplayName(value = "관리자가 숨긴 포스트잇을 신고하면 RollingPaperTypeException이 발생한다.")
    fun hiddenPostItReportTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItHidden(postItId = POST_IT_ID)

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
                command = createPostItReportCommand()
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(0, findPostItReportRows(postItId = POST_IT_ID).size) }
        )
    }

    @Test
    @DisplayName(value = "작성자가 포스트잇을 삭제하면 삭제 시각이 마이크로초까지 저장된다.")
    fun authorPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItDeleteCommand(
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        assertAll(
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 다른 사람의 포스트잇을 삭제할 수 있다.")
    fun ownerOtherPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperPostItDeleteCommand(
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        assertTrue(findPostItDeleted(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 익명 포스트잇을 삭제할 수 있다.")
    fun ownerAnonymousPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = null
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperPostItDeleteCommand(
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        assertTrue(findPostItDeleted(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 삭제하면 CommonException이 발생한다.")
    fun otherUserPostItDeleteForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperPostItDeleteCommand(
                    postItId = POST_IT_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun missingPostItDeleteTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = RollingPaperPostItDeleteCommand(
                    postItId = MISSING_POST_IT_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 삭제하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItDeleteTest() {
        val deletedRollingPaperSeq = insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = deletedRollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = RollingPaperPostItDeleteCommand(
                    postItId = POST_IT_ID,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "이미 삭제한 포스트잇을 다시 삭제해도 처음 삭제 시각이 유지된다.")
    fun deletedPostItDeleteAgainTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItDeleteCommand(
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItDeleteCommand(
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT.plusSeconds(60)
            )
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findPostItDeletedAt(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 이미 삭제된 포스트잇을 삭제하면 CommonException이 발생한다.")
    fun otherUserDeletedPostItDeleteForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperPostItDeleteCommand(
                    postItId = POST_IT_ID,
                    deletedAt = DELETED_AT.plusSeconds(60)
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "복구한 포스트잇을 다시 삭제하면 새 삭제 시각이 저장된다.")
    fun restoredPostItDeleteAgainTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItDeleteCommand(
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT
            )
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItRestoreCommand(
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT.plusSeconds(5)
            )
        )

        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItDeleteCommand(
                postItId = POST_IT_ID,
                deletedAt = DELETED_AT.plusSeconds(60)
            )
        )

        assertAll(
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT.plusSeconds(60), UTC), findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "같은 포스트잇의 동시 삭제 요청이 모두 성공한다. 포스트잇이 삭제 상태로 저장된다.")
    fun concurrentPostItDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) { index ->
                {
                    rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                        tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                        command = RollingPaperPostItDeleteCommand(
                            postItId = POST_IT_ID,
                            deletedAt = DELETED_AT.plusSeconds(index.toLong())
                        )
                    )
                }
            }
        )

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 지 10초가 되는 시각에 복구하면 포스트잇이 복구된다.")
    fun postItRestoreWithinTimeTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItRestoreCommand(
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT.plus(RESTORABLE_DURATION)
            )
        )

        assertAll(
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertNull(findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 주인은 다른 사람의 포스트잇을 복구할 수 있다.")
    fun ownerPostItRestoreTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperPostItRestoreCommand(
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT
            )
        )

        assertFalse(findPostItDeleted(postItId = POST_IT_ID))
    }

    @Test
    @DisplayName(value = "삭제한 지 10초가 지나서 복구하면 RollingPaperTypeException이 발생한다.")
    fun postItRestoreAfterTimeTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = RollingPaperPostItRestoreCommand(
                    postItId = POST_IT_ID,
                    restoredAt = DELETED_AT.plus(RESTORABLE_DURATION).plusNanos(1_000)
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_RESTORE_EXPIRED, exception.codeAndMessage) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 복구하면 CommonException이 발생한다.")
    fun otherUserPostItRestoreForbiddenTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<CommonException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = RollingPaperPostItRestoreCommand(
                    postItId = POST_IT_ID,
                    restoredAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 복구하면 RollingPaperTypeException이 발생한다.")
    fun missingPostItRestoreTest() {
        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = RollingPaperPostItRestoreCommand(
                    postItId = MISSING_POST_IT_ID,
                    restoredAt = DELETED_AT
                )
            )
        }

        assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제되지 않은 포스트잇을 복구하면 변경되지 않는다.")
    fun activePostItRestoreTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )

        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
            command = RollingPaperPostItRestoreCommand(
                postItId = POST_IT_ID,
                restoredAt = DELETED_AT
            )
        )

        assertAll(
            { assertFalse(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertNull(findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 롤링 페이퍼의 포스트잇을 복구하면 RollingPaperTypeException이 발생한다.")
    fun deletedRollingPaperPostItRestoreTest() {
        val deletedRollingPaperSeq = insertRollingPaper(
            rollingPaperId = DELETED_ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = true
        )
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = deletedRollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        updatePostItDeletion(
            postItId = POST_IT_ID,
            deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        )

        val exception = assertThrows<RollingPaperTypeException> {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ),
                command = RollingPaperPostItRestoreCommand(
                    postItId = POST_IT_ID,
                    restoredAt = DELETED_AT
                )
            )
        }

        assertAll(
            { assertEquals(POST_IT_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇의 수정과 삭제를 동시에 요청해도 포스트잇은 삭제 상태로 저장된다.")
    fun concurrentPostItUpdateAndDeleteTest() {
        insertPostIt(
            postItId = POST_IT_ID,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = AUTHOR_USER_SEQ
        )
        val tlUser = createThanksLetterUser(userSeq = AUTHOR_USER_SEQ)

        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    rollingPaperPostItCommandService.updateRollingPaperPostIt(
                        tlUser = tlUser,
                        command = createPostItUpdateCommand()
                    )
                },
                {
                    rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                        tlUser = tlUser,
                        command = RollingPaperPostItDeleteCommand(
                            postItId = POST_IT_ID,
                            deletedAt = DELETED_AT
                        )
                    )
                }
            )
        )

        assertAll(
            { assertTrue(results[1].isSuccess) },
            { assertTrue(findPostItDeleted(postItId = POST_IT_ID)) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findPostItDeletedAt(postItId = POST_IT_ID)) }
        )
    }

    private fun createPostItCreateCommand(
        rollingPaperId: String,
        anonymous: Boolean,
        authorName: String?
    ): RollingPaperPostItCreateCommand {
        return RollingPaperPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = anonymous,
            authorName = authorName,
            content = CONTENT,
            colorCode = PINK,
            displayStyle = NOTE,
            textSize = L,
            positionX = 120,
            positionY = 80,
            width = 220,
            height = 140,
            rotation = -5
        )
    }

    private fun createSharedPostItCreateCommand(
        anonymous: Boolean,
        authorName: String?
    ): RollingPaperSharedPostItCreateCommand {
        return RollingPaperSharedPostItCreateCommand(
            shareToken = SHARE_TOKEN,
            anonymous = anonymous,
            authorName = authorName,
            content = CONTENT,
            colorCode = PINK,
            displayStyle = NOTE,
            textSize = L,
            positionX = 120,
            positionY = 80,
            width = 220,
            height = 140,
            rotation = -5
        )
    }

    private fun createPostItUpdateCommand(): RollingPaperPostItUpdateCommand {
        return RollingPaperPostItUpdateCommand(
            postItId = POST_IT_ID,
            content = UPDATED_CONTENT,
            colorCode = BLUE,
            displayStyle = TEXT,
            textSize = S,
            width = 300,
            height = 200
        )
    }

    private fun createPostItLayoutUpdateCommand(): RollingPaperPostItLayoutUpdateCommand {
        return RollingPaperPostItLayoutUpdateCommand(
            postItId = POST_IT_ID,
            positionX = 240,
            positionY = 160,
            rotation = 10
        )
    }

    private fun createPostItReportCommand(): RollingPaperPostItReportCommand {
        return RollingPaperPostItReportCommand(
            postItId = POST_IT_ID,
            reasonCode = ABUSE,
            detail = REPORT_DETAIL
        )
    }
}
