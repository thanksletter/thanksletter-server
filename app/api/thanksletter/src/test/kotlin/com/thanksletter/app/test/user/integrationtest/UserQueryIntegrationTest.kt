package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserPaperGuideUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserStatusMessageUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.domain.user.PaperGuide
import com.thanksletter.domain.user.TermsCode.PRIVACY
import com.thanksletter.domain.user.TermsCode.SERVICE
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.YELLOW
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.M
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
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
import org.springframework.transaction.support.TransactionTemplate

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
        private val CREATED_AT: Instant = Instant.parse("2026-12-01T09:00:00Z")
    }

    @Autowired
    private lateinit var userQueryService: UserQueryUseCase

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var userQueryRepository: UserQueryRepository

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteTrashCommandService: NoteTrashCommandUseCase

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @Autowired
    private lateinit var rollingPaperPostItCommandRepository: RollingPaperPostItCommandRepository

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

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
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = PROFILE_IMAGE_URL,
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
        val user = userQueryRepository.findActiveByUserSeq(userSeq = USER_SEQ)!!

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(USER_SEQ, userProfile.userSeq) },
            { assertEquals(user.uid, userProfile.uid) },
            { assertEquals(NICKNAME, userProfile.nickname) },
            { assertEquals(PROFILE_IMAGE_URL, userProfile.profileImageUrl) },
            { assertTrue(userProfile.friendListPublic) },
            { assertTrue(userProfile.invitationAutoFriend) }
        )
    }

    @Test
    @DisplayName(value = "카카오 프로필 사진이 없으면 프로필 사진 주소는 null이다.")
    fun emptyProfileImageUrlTest() {
        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertNull(userProfile.profileImageUrl)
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
        val command = UserTermsAgreementCreateCommand(termsCodes = setOf(SERVICE, PRIVACY))
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertTrue(userProfile.termsAgreed)
    }

    @Test
    @DisplayName(value = "서비스 이용약관에만 동의한 사용자면 약관 동의 여부가 거짓이다.")
    fun serviceTermsOnlyAgreedTest() {
        val command = UserTermsAgreementCreateCommand(termsCodes = setOf(SERVICE))
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertFalse(userProfile.termsAgreed)
    }

    @Test
    @DisplayName(value = "서비스 이용약관과 개인정보 수집·이용 동의 모두 현재 버전에 동의했으면 현재 약관 동의 확인 결과가 참이다.")
    fun allCurrentTermsAgreementExistsTest() {
        val command = UserTermsAgreementCreateCommand(termsCodes = setOf(SERVICE, PRIVACY))
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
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
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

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
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val receivedNoteSendCommand = NoteSendCommand(
            recipientUserSeq = USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        repeat(times = 2) {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                command = receivedNoteSendCommand
            )
        }
        val sentNoteSendCommand = NoteSendCommand(
            recipientUserSeq = FRIEND_USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = sentNoteSendCommand
        )
        val rollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = USER_SEQ,
            paperType = PERSONAL,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperByRollingPaperId(rollingPaperId = rollingPaperId)
        val postItCreateCommand = RollingPaperSharedPostItCreateCommand(
            shareToken = rollingPaper.shareToken,
            anonymous = false,
            authorName = null,
            content = "고마워",
            colorCode = YELLOW,
            displayStyle = NOTE,
            textSize = M,
            positionX = 100,
            positionY = 100,
            width = 220,
            height = 140,
            rotation = 0
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            rollingPaperId = rollingPaper.rollingPaperId,
            command = postItCreateCommand
        )
        val noAuthorPostIt = RollingPaperPostItJpaEntity(
            postItId = "postit0002",
            rollingPaperSeq = rollingPaper.seq!!,
            authorUserSeq = null,
            authorName = "지민",
            _content = "고마워",
            _colorCode = YELLOW,
            _displayStyle = NOTE,
            _textSize = M,
            _positionX = 100,
            _positionY = 100,
            _width = 220,
            _height = 140,
            _rotation = 0
        )
        transactionTemplate.executeWithoutResult { rollingPaperPostItCommandRepository.save(postIt = noAuthorPostIt) }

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
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = BLOCKED_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = WITHDRAWN_USER_SEQ
        )
        val receivedNoteSendCommand = NoteSendCommand(
            recipientUserSeq = USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = BLOCKED_USER_SEQ),
            command = receivedNoteSendCommand
        )
        val trashedNoteSeq = noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = WITHDRAWN_USER_SEQ),
            command = receivedNoteSendCommand
        )
        val sentNoteSendCommand = NoteSendCommand(
            recipientUserSeq = BLOCKED_USER_SEQ,
            content = "고마워",
            signature = "지민",
            fileIds = emptyList()
        )
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = sentNoteSendCommand
        )
        val noteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(trashedNoteSeq),
            trashedAt = CREATED_AT
        )
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = noteRemoveCommand
        )
        val rollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = USER_SEQ,
            paperType = PERSONAL,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperByRollingPaperId(rollingPaperId = rollingPaperId)
        val postItCreateCommand = RollingPaperSharedPostItCreateCommand(
            shareToken = rollingPaper.shareToken,
            anonymous = false,
            authorName = null,
            content = "고마워",
            colorCode = YELLOW,
            displayStyle = NOTE,
            textSize = M,
            positionX = 100,
            positionY = 100,
            width = 220,
            height = 140,
            rotation = 0
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = BLOCKED_USER_SEQ),
            rollingPaperId = rollingPaper.rollingPaperId,
            command = postItCreateCommand
        )
        val groupRollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = USER_SEQ,
            paperType = GROUP,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val groupRollingPaperId = rollingPaperCommandService.createRollingPaper(command = groupRollingPaperCreateCommand)
        val groupRollingPaper = rollingPaperQueryService.findRollingPaperByRollingPaperId(rollingPaperId = groupRollingPaperId)
        val hiddenPostIt = RollingPaperPostItJpaEntity(
            postItId = "postit0001",
            rollingPaperSeq = rollingPaper.seq!!,
            authorUserSeq = null,
            authorName = "지민",
            _content = "고마워",
            _colorCode = YELLOW,
            _displayStyle = NOTE,
            _textSize = M,
            _positionX = 100,
            _positionY = 100,
            _width = 220,
            _height = 140,
            _rotation = 0,
            hiddenAt = LocalDateTime.ofInstant(CREATED_AT, UTC)
        )
        val groupPostIt = RollingPaperPostItJpaEntity(
            postItId = "postit0002",
            rollingPaperSeq = groupRollingPaper.seq!!,
            authorUserSeq = null,
            authorName = "지민",
            _content = "고마워",
            _colorCode = YELLOW,
            _displayStyle = NOTE,
            _textSize = M,
            _positionX = 100,
            _positionY = 100,
            _width = 220,
            _height = 140,
            _rotation = 0
        )
        transactionTemplate.executeWithoutResult {
            rollingPaperPostItCommandRepository.save(postIt = hiddenPostIt)
            rollingPaperPostItCommandRepository.save(postIt = groupPostIt)
        }
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = userBlockCreateCommand
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = WITHDRAWN_USER_SEQ))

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
        val personalRollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = USER_SEQ,
            paperType = PERSONAL,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        rollingPaperCommandService.createRollingPaper(command = personalRollingPaperCreateCommand)
        val deletedRollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = USER_SEQ,
            paperType = GROUP,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val deletedRollingPaperId = rollingPaperCommandService.createRollingPaper(command = deletedRollingPaperCreateCommand)
        val rollingPaperDeleteCommand = RollingPaperDeleteCommand(
            rollingPaperId = deletedRollingPaperId,
            deletedAt = CREATED_AT
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = rollingPaperDeleteCommand
        )
        val joinedRollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = FRIEND_USER_SEQ,
            paperType = GROUP,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val joinedRollingPaperId = rollingPaperCommandService.createRollingPaper(command = joinedRollingPaperCreateCommand)
        val joinedRollingPaper = rollingPaperQueryService.findRollingPaperByRollingPaperId(rollingPaperId = joinedRollingPaperId)
        val rollingPaperJoinCommand = RollingPaperJoinCommand(
            shareToken = joinedRollingPaper.shareToken,
            password = null,
            joinedAt = CREATED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            rollingPaperId = joinedRollingPaperId,
            command = rollingPaperJoinCommand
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

    @Test
    @DisplayName(value = "UID로 사용자를 조회하면 회원 번호와 닉네임을 응답한다.")
    fun userByUidFindTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "uid-subject"
        )
        val socialProfile = SocialProfile(
            nickname = SEARCHED_NICKNAME,
            profileImageUrl = null,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val userCreateCommand = UserCreateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile,
            createdAt = CREATED_AT
        )
        val userSeq = userCommandService.createUserIfAbsent(command = userCreateCommand)
        val uid = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = userSeq)).uid

        val user = userQueryService.findUserByUid(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            uid = uid
        )

        assertAll(
            { assertEquals(userSeq, user.userSeq) },
            { assertEquals(SEARCHED_NICKNAME, user.nickname) }
        )
    }

    @Test
    @DisplayName(value = "UID를 소문자로 입력해도 사용자를 조회한다.")
    fun lowercaseUidFindTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "uid-subject"
        )
        val socialProfile = SocialProfile(
            nickname = SEARCHED_NICKNAME,
            profileImageUrl = null,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val userCreateCommand = UserCreateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile,
            createdAt = CREATED_AT
        )
        val userSeq = userCommandService.createUserIfAbsent(command = userCreateCommand)
        val uid = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = userSeq)).uid

        val user = userQueryService.findUserByUid(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            uid = uid.lowercase()
        )

        assertEquals(userSeq, user.userSeq)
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
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "uid-subject"
        )
        val socialProfile = SocialProfile(
            nickname = SEARCHED_NICKNAME,
            profileImageUrl = null,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val userCreateCommand = UserCreateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile,
            createdAt = CREATED_AT
        )
        val userSeq = userCommandService.createUserIfAbsent(command = userCreateCommand)
        val uid = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = userSeq)).uid
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = userSeq))

        val exception = assertThrows<UserTypeException> {
            userQueryService.findUserByUid(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                uid = uid
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "UID에 해당하는 사용자가 나를 차단했으면 UserNotFoundException이 발생한다.")
    fun blockedByUidUserRejectionTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "uid-subject"
        )
        val socialProfile = SocialProfile(
            nickname = SEARCHED_NICKNAME,
            profileImageUrl = null,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        val userCreateCommand = UserCreateCommand(
            socialAccount = socialAccount,
            socialProfile = socialProfile,
            createdAt = CREATED_AT
        )
        val userSeq = userCommandService.createUserIfAbsent(command = userCreateCommand)
        val uid = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = userSeq)).uid
        val command = UserBlockCreateCommand(blockedUserSeq = USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            command = command
        )

        val exception = assertThrows<UserTypeException> {
            userQueryService.findUserByUid(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                uid = uid
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "직접 등록한 사진이 없는 사용자의 미리보기를 조회하면 닉네임과 카카오 프로필 사진 주소를 응답한다.")
    fun kakaoProfileImageUserPreviewTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = PROFILE_IMAGE_URL,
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

        val userPreview = userQueryService.findUserPreviewByUserSeq(userSeq = USER_SEQ)

        assertAll(
            { assertEquals(NICKNAME, userPreview.nickname) },
            { assertEquals(PROFILE_IMAGE_URL, userPreview.profileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "직접 등록한 사진이 있는 사용자의 미리보기를 조회하면 카카오 프로필 사진 대신 등록한 사진의 열람 주소를 응답한다.")
    fun uploadedProfileImageUserPreviewTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = PROFILE_IMAGE_URL,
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
        val imageUploadCreateCommand = ImageUploadCreateCommand(
            fileId = PROFILE_IMAGE_FILE_ID,
            objectKey = "profiles/$PROFILE_IMAGE_FILE_ID.png",
            contentType = "image/png",
            fileSize = 10L
        )
        imageCommandService.createImageUploads(
            userSeq = USER_SEQ,
            commands = listOf(imageUploadCreateCommand)
        )
        val profileImageUpdateCommand = ProfileImageUpdateCommand(fileId = PROFILE_IMAGE_FILE_ID)
        userCommandService.updateProfileImage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = profileImageUpdateCommand
        )

        val userPreview = userQueryService.findUserPreviewByUserSeq(userSeq = USER_SEQ)

        assertAll(
            { assertEquals(NICKNAME, userPreview.nickname) },
            { assertTrue(userPreview.profileImageUrl!!.contains("profiles/$PROFILE_IMAGE_FILE_ID.png")) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 미리보기를 조회하면 닉네임과 프로필 사진 주소는 null이다.")
    fun withdrawnUserPreviewTest() {
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = PROFILE_IMAGE_URL,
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
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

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
        insertUserSocialAccount(
            userSeq = BLOCKED_USER_SEQ,
            nickname = "차단"
        )
        val rollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = USER_SEQ,
            paperType = PERSONAL,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        val rollingPaper = rollingPaperQueryService.findRollingPaperByRollingPaperId(rollingPaperId = rollingPaperId)
        val postItCreateCommand = RollingPaperSharedPostItCreateCommand(
            shareToken = rollingPaper.shareToken,
            anonymous = true,
            authorName = null,
            content = "고마워",
            colorCode = YELLOW,
            displayStyle = NOTE,
            textSize = M,
            positionX = 100,
            positionY = 100,
            width = 220,
            height = 140,
            rotation = 0
        )
        rollingPaperPostItCommandService.createSharedRollingPaperPostIt(
            tlUser = createThanksLetterUser(userSeq = BLOCKED_USER_SEQ),
            rollingPaperId = rollingPaper.rollingPaperId,
            command = postItCreateCommand
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = userBlockCreateCommand
        )

        val userStats = userQueryService.findUserStats(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertEquals(1L, userStats.postItCount)
    }

    @Test
    @DisplayName(value = "내 정보를 조회하면 상태 메시지와 가입 시각을 응답한다.")
    fun statusMessageAndJoinedAtTest() {
        val command = UserStatusMessageUpdateCommand(statusMessage = "요즘 감사한 일이 많아요")
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )
        val user = userQueryRepository.findActiveByUserSeq(userSeq = USER_SEQ)!!

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals("요즘 감사한 일이 많아요", userProfile.statusMessage) },
            { assertEquals(user.createdAt, userProfile.joinedAt) }
        )
    }

    @Test
    @DisplayName(value = "내 정보를 조회하면 롤링 페이퍼 안내 확인 여부를 응답한다.")
    fun paperGuideSeenTest() {
        PaperGuide.entries.forEach {
            val command = UserPaperGuideUpdateCommand(guide = it)
            userCommandService.updatePaperGuide(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertTrue(userProfile.paperWelcomeSeen) },
            { assertTrue(userProfile.paperCoachSeen) },
            { assertTrue(userProfile.paperShareSeen) }
        )
    }
}
