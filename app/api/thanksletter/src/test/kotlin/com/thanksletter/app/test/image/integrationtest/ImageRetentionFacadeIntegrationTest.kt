package com.thanksletter.app.test.image.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.command.ImageAttachCommand
import com.thanksletter.app.core.image.application.service.ImageFileStorageService
import com.thanksletter.app.core.image.exception.FileStorageUnavailableException
import com.thanksletter.app.core.image.exception.ImageUploadNotFoundException
import com.thanksletter.app.core.image.facade.ImageRetentionFacade
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.external.storage.s3.S3FileStorageClient
import com.thanksletter.modules.lock.exception.LockTypeException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse
import software.amazon.awssdk.services.s3.model.S3Error
import software.amazon.awssdk.services.s3.model.S3Exception

@DisplayName(value = "[IntegrationTest] 미첨부 사진 삭제 선점 및 재시도")
internal class ImageRetentionFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val RETENTION_LOCK_KEY = "lock:image-retention:all"
        private const val USER_SEQ = 1L
        private const val FIRST = "0193a1b2-c3d4-7e5f-8a6b-000000000001"
        private const val SECOND = "0193a1b2-c3d4-7e5f-8a6b-000000000002"
        private val NOW = Instant.parse("2026-12-06T19:00:00Z")
        private val CREATED_AT = LocalDateTime.ofInstant(NOW, UTC).minusDays(2)
    }

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var commands: ImageCommandUseCase

    @Autowired
    private lateinit var imageRetentionFacade: ImageRetentionFacade

    @Autowired
    private lateinit var queries: ImageQueryUseCase

    private val s3 = mockk<S3Client>()

    @Test
    @DisplayName(value = "다른 서버가 사진 정리를 실행하는 동안 정리를 시작하면 LockTypeException이 발생한다.")
    fun retentionLockTest() {
        val lock = redissonClient.getLock(RETENTION_LOCK_KEY)
        lock.lock()

        val result = try {
            CompletableFuture.supplyAsync {
                runCatching { imageRetentionFacade.deleteUnattachedImages(now = NOW) }
            }.get()
        } finally {
            lock.unlock()
        }

        assertTrue(result.exceptionOrNull() is LockTypeException)
    }

    @Test
    @DisplayName(value = "후보 조회 이후 먼저 첨부되면 삭제를 선점하지 못한다.")
    fun attachmentWinsTest() {
        insertImageUpload(USER_SEQ, FIRST, CREATED_AT)
        val candidates = queries.findUnattachedImageUploadSeqs(0L, NOW, 10)
        assertEquals(1, candidates.size)
        attach(FIRST)

        assertTrue(commands.claimUnattachedImageUploads(candidates).isEmpty())
        assertEquals(FIRST, queries.findUploadsToValidate(USER_SEQ, listOf(FIRST), false).single().fileId)
    }

    @Test
    @DisplayName(value = "부분 실패 시 실패한 사진은 선점 상태로 남고 조회와 첨부가 차단되며 다음 실행에서 그 사진만 재시도한다.")
    fun partialFailureTest() {
        insertImageUpload(USER_SEQ, FIRST, CREATED_AT)
        insertImageUpload(USER_SEQ, SECOND, CREATED_AT)
        val error = S3Error.builder().key("notes/$SECOND.png").code("AccessDenied").build()
        every { s3.deleteObjects(any<DeleteObjectsRequest>()) } returnsMany listOf(
            DeleteObjectsResponse.builder().errors(error).build(),
            DeleteObjectsResponse.builder().build()
        )
        val facade = facade()

        assertThrows(FileStorageUnavailableException::class.java) { facade.deleteUnattachedImages(NOW) }
        assertEquals(SECOND, findImageUploadRows().single()["file_id"])
        assertThrows(ImageUploadNotFoundException::class.java) { attach(SECOND) }
        assertThrows(ImageUploadNotFoundException::class.java) {
            queries.findUploadsToValidate(USER_SEQ, listOf(SECOND), false)
        }

        assertEquals(1, facade.deleteUnattachedImages(NOW))
        assertTrue(findImageUploadRows().isEmpty())
        verify(exactly = 1) {
            s3.deleteObjects(match<DeleteObjectsRequest> { request ->
                request.delete().objects().map { it.key() } == listOf("notes/$SECOND.png")
            })
        }
    }

    @Test
    @DisplayName(value = "저장소 호출 자체가 실패해도 선점이 유지되고 다음 실행에서 재시도한다.")
    fun storageFailureTest() {
        insertImageUpload(USER_SEQ, FIRST, CREATED_AT)
        every { s3.deleteObjects(any<DeleteObjectsRequest>()) } throws S3Exception.builder().statusCode(503).build()
        val facade = facade()

        assertThrows(FileStorageUnavailableException::class.java) { facade.deleteUnattachedImages(NOW) }
        assertThrows(ImageUploadNotFoundException::class.java) { attach(FIRST) }
        every { s3.deleteObjects(any<DeleteObjectsRequest>()) } returns DeleteObjectsResponse.builder().build()
        assertEquals(1, facade.deleteUnattachedImages(NOW))
        assertTrue(findImageUploadRows().isEmpty())
    }

    @Test
    @DisplayName(value = "첨부한 사진은 정리 대상에서 빠지고, 첨부한 쪽지의 사진을 지우면 다시 정리 대상이 된다.")
    fun detachAfterImageDeleteTest() {
        insertImageUpload(USER_SEQ, FIRST, CREATED_AT)
        attach(FIRST)

        assertTrue(queries.findUnattachedImageUploadSeqs(0L, NOW, 10).isEmpty())

        commands.deleteImagesByImageTypeAndTargetSeqs(imageType = NOTE, targetSeqs = listOf(1L))

        assertEquals(1, queries.findUnattachedImageUploadSeqs(0L, NOW, 10).size)
        assertEquals(false, findImageUploadRows().single()["attached"])
    }

    private fun attach(fileId: String) {
        commands.attachImages(
            userSeq = USER_SEQ,
            command = ImageAttachCommand(imageType = NOTE, targetSeq = 1L, fileIds = listOf(fileId))
        )
    }

    private fun facade(): ImageRetentionFacade {
        val client = S3FileStorageClient(s3Client = s3, s3Presigner = mockk(), bucket = FILE_STORAGE_BUCKET)
        return ImageRetentionFacade(commands, queries, ImageFileStorageService(client))
    }
}
