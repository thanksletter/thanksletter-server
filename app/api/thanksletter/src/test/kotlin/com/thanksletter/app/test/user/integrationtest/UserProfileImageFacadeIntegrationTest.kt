package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUploadCommand
import com.thanksletter.app.core.user.application.dto.command.ProfileImageUploadDto
import com.thanksletter.app.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.USER_PROFILE
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 프로필 사진 업로드, 변경, 삭제 통합 테스트")
internal class UserProfileImageFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val NO_IMAGE_USER_SEQ = 3L
        private const val CONCURRENT_USER_COUNT = 8L
        private const val CONTENT_TYPE = "image/png"
        private const val KAKAO_IMAGE_URL = "https://image.example.com/profile.jpg"
        private val PHOTO_BYTES = "thanks-letter-profile".toByteArray()
        private val ISSUED_AT: Instant = Instant.parse("2026-12-06T12:00:00Z")
        private val UNATTACHED_CREATED_BEFORE: Instant = Instant.parse("2100-01-01T00:00:00Z")
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var userProfileImageFacade: UserProfileImageFacade

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var userWithdrawalFacade: UserWithdrawalFacade

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var imageUploadQueryRepository: ImageUploadQueryRepository

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "윤기"
        )
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = KAKAO_IMAGE_URL,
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
    @DisplayName(value = "업로드를 마친 사진으로 변경하면 프로필 사진으로 저장하고 내 정보에서 사진을 열 수 있는 주소를 받는다.")
    fun profileImageUpdateTest() {
        val upload = issueAndPutUpload()

        updateProfileImage(fileId = upload.fileId)

        val userProfile = userProfileImageFacade.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        val image = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = USER_SEQ
        ).single()
        assertAll(
            { assertEquals("profiles/${upload.fileId}.png", upload.objectKey) },
            { assertEquals(upload.fileId, image.fileId) },
            { assertEquals(upload.fileId, userProfile.profileImageFileId) },
            { assertArrayEquals(PHOTO_BYTES, getPhoto(url = userProfile.profileImageUrl!!)) }
        )
    }

    @Test
    @DisplayName(value = "직접 등록한 사진이 없으면 카카오 프로필 사진을 응답한다.")
    fun kakaoProfileImageTest() {
        val userProfile = userProfileImageFacade.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(KAKAO_IMAGE_URL, userProfile.profileImageUrl) },
            { assertNull(userProfile.profileImageFileId) }
        )
    }

    @Test
    @DisplayName(value = "여러 사용자의 프로필 사진을 조회하면 직접 등록한 사진, 카카오 프로필 사진 순서로 응답하고 사진이 없는 사용자는 제외한다.")
    fun profileImageUrlsTest() {
        val upload = issueAndPutUpload(userSeq = OTHER_USER_SEQ)
        updateProfileImage(
            fileId = upload.fileId,
            userSeq = OTHER_USER_SEQ
        )
        insertUserSocialAccount(
            userSeq = NO_IMAGE_USER_SEQ,
            nickname = "하윤"
        )
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = "subject-$OTHER_USER_SEQ"
        )
        val socialProfile = SocialProfile(
            nickname = null,
            profileImageUrl = KAKAO_IMAGE_URL,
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

        val profileImageUrls = userProfileImageFacade.findProfileImageUrlsByUserSeqs(
            userSeqs = listOf(USER_SEQ, OTHER_USER_SEQ, NO_IMAGE_USER_SEQ)
        )

        assertAll(
            { assertEquals(setOf(USER_SEQ, OTHER_USER_SEQ), profileImageUrls.keys) },
            { assertEquals(KAKAO_IMAGE_URL, profileImageUrls[USER_SEQ]) },
            { assertArrayEquals(PHOTO_BYTES, getPhoto(url = profileImageUrls.getValue(OTHER_USER_SEQ))) }
        )
    }

    @Test
    @DisplayName(value = "사진을 다시 변경하면 새 사진만 남고 이전 사진은 정리 대상이 된다.")
    fun profileImageReplaceTest() {
        val previous = issueAndPutUpload()
        val next = issueAndPutUpload()
        updateProfileImage(fileId = previous.fileId)

        updateProfileImage(fileId = next.fileId)

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = USER_SEQ
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        val previousUpload = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = USER_SEQ,
            fileIds = listOf(previous.fileId)
        ).single()
        assertAll(
            { assertEquals(listOf(next.fileId), images.map { it.fileId }) },
            { assertEquals(listOf(previousUpload.seq), unattachedImageUploadSeqs) }
        )
    }

    @Test
    @DisplayName(value = "같은 사진으로 두 번 변경해도 사진이 유지된다.")
    fun sameProfileImageUpdateTest() {
        val upload = issueAndPutUpload()
        updateProfileImage(fileId = upload.fileId)

        updateProfileImage(fileId = upload.fileId)

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = USER_SEQ
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        assertAll(
            { assertEquals(listOf(upload.fileId), images.map { it.fileId }) },
            { assertTrue(unattachedImageUploadSeqs.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "사진을 삭제하면 카카오 프로필 사진을 응답하고, 같은 파일 ID로 다시 변경하면 사진이 복구된다.")
    fun profileImageDeleteAndRestoreTest() {
        val upload = issueAndPutUpload()
        updateProfileImage(fileId = upload.fileId)

        userCommandService.deleteProfileImage(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        val deletedProfile = userProfileImageFacade.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        updateProfileImage(fileId = upload.fileId)

        val restoredProfile = userProfileImageFacade.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertEquals(KAKAO_IMAGE_URL, deletedProfile.profileImageUrl) },
            { assertNull(deletedProfile.profileImageFileId) },
            { assertEquals(upload.fileId, restoredProfile.profileImageFileId) }
        )
    }

    @Test
    @DisplayName(value = "파일 저장소에 올리지 않은 사진으로 변경하면 예외가 발생하고 이전 사진을 유지한다.")
    fun notUploadedProfileImageTest() {
        val previous = issueAndPutUpload()
        updateProfileImage(fileId = previous.fileId)
        val notUploaded = issueUpload(userSeq = USER_SEQ)

        val exception = assertThrows<ImageTypeException> { updateProfileImage(fileId = notUploaded.fileId) }

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = USER_SEQ
        )
        assertAll(
            { assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage) },
            { assertEquals(listOf(previous.fileId), images.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 올린 사진으로 변경하면 예외가 발생한다.")
    fun otherUserProfileImageTest() {
        val upload = issueAndPutUpload(userSeq = OTHER_USER_SEQ)

        val exception = assertThrows<ImageTypeException> { updateProfileImage(fileId = upload.fileId) }

        assertEquals(IMAGE_UPLOAD_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "쪽지에 첨부한 사진으로 변경하면 예외가 발생하고 이전 사진을 유지한다.")
    fun notePhotoProfileImageTest() {
        val previous = issueAndPutUpload()
        updateProfileImage(fileId = previous.fileId)
        val notePhoto = issueAndPutUpload()
        val command = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = USER_SEQ,
            fileIds = listOf(notePhoto.fileId)
        )
        imageCommandService.attachImages(
            userSeq = USER_SEQ,
            command = command
        )

        val exception = assertThrows<ImageTypeException> { updateProfileImage(fileId = notePhoto.fileId) }

        val userProfile = userProfileImageFacade.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertEquals(previous.fileId, userProfile.profileImageFileId) }
        )
    }

    @Test
    @DisplayName(value = "사용자 번호와 같은 번호의 쪽지 사진은 프로필 사진을 삭제해도 유지된다.")
    fun sameTargetSeqNotePhotoKeepTest() {
        val notePhoto = issueAndPutUpload()
        val command = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = USER_SEQ,
            fileIds = listOf(notePhoto.fileId)
        )
        imageCommandService.attachImages(
            userSeq = USER_SEQ,
            command = command
        )

        userCommandService.deleteProfileImage(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = USER_SEQ
        )
        assertEquals(listOf(notePhoto.fileId), images.map { it.fileId })
    }

    @Test
    @DisplayName(value = "서로 다른 사진으로 동시에 변경해도 모두 성공하고 사진은 한 장만 남는다.")
    fun concurrentProfileImageUpdateTest() {
        val uploads = listOf(issueAndPutUpload(), issueAndPutUpload(), issueAndPutUpload())

        val results = ConcurrencyExecutor.run(tasks = uploads.map { { updateProfileImage(fileId = it.fileId) } })

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = USER_SEQ
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(1, images.size) },
            { assertEquals(uploads.size - 1, unattachedImageUploadSeqs.size) }
        )
    }

    @Test
    @DisplayName(value = "여러 사용자가 동시에 첫 프로필 사진을 등록해도 모두 성공한다.")
    fun concurrentFirstProfileImageTest() {
        val userSeqs = (USER_SEQ..CONCURRENT_USER_COUNT).toList()
        userSeqs.filter { OTHER_USER_SEQ < it }.forEach {
            insertUserSocialAccount(
                userSeq = it,
                nickname = "사용자$it"
            )
        }
        val uploads = userSeqs.associateWith { issueAndPutUpload(userSeq = it) }

        val results = ConcurrencyExecutor.run(
            tasks = uploads.map { (userSeq, upload) ->
                {
                    updateProfileImage(
                        fileId = upload.fileId,
                        userSeq = userSeq
                    )
                }
            }
        )

        val imagesByUserSeq = imageQueryService.findImagesByImageTypeAndTargetSeqs(
            imageType = USER_PROFILE,
            targetSeqs = userSeqs
        )
        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(uploads.mapValues { listOf(it.value.fileId) }, imagesByUserSeq.mapValues { (_, images) -> images.map { it.fileId } }) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴해도 프로필 사진은 삭제하지 않는다.")
    fun withdrawnUserProfileImageTest() {
        val upload = issueAndPutUpload()
        updateProfileImage(fileId = upload.fileId)

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = USER_SEQ
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        assertAll(
            { assertEquals(listOf(upload.fileId), images.map { it.fileId }) },
            { assertTrue(unattachedImageUploadSeqs.isEmpty()) }
        )
    }

    private fun updateProfileImage(
        fileId: String,
        userSeq: Long = USER_SEQ
    ) {
        val command = ProfileImageUpdateCommand(fileId = fileId)
        userProfileImageFacade.updateProfileImage(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            command = command
        )
    }

    private fun issueUpload(userSeq: Long): ProfileImageUploadDto {
        val command = ProfileImageUploadCommand(
            contentType = CONTENT_TYPE,
            fileSize = PHOTO_BYTES.size.toLong()
        )
        return userProfileImageFacade.issueProfileImageUpload(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            command = command,
            issuedAt = ISSUED_AT
        )
    }

    private fun issueAndPutUpload(userSeq: Long = USER_SEQ): ProfileImageUploadDto {
        val upload = issueUpload(userSeq = userSeq)
        val request = HttpRequest.newBuilder(URI.create(upload.uploadUrl))
            .header("Content-Type", CONTENT_TYPE)
            .header("If-None-Match", "*")
            .PUT(BodyPublishers.ofByteArray(PHOTO_BYTES))
            .build()
        httpClient.send(request, BodyHandlers.discarding())
        return upload
    }

    private fun getPhoto(url: String): ByteArray {
        val request = HttpRequest.newBuilder(URI.create(url))
            .GET()
            .build()
        return httpClient.send(request, BodyHandlers.ofByteArray()).body()
    }
}
