package com.thanksletter.external.storage.s3

import com.thanksletter.external.storage.FileStorageClient
import com.thanksletter.external.storage.s3.exception.S3FileStorageException
import java.time.Duration
import software.amazon.awssdk.awscore.AwsRequestOverrideConfiguration
import software.amazon.awssdk.core.exception.SdkException
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.Delete
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest
import software.amazon.awssdk.services.s3.model.GetObjectRequest
import software.amazon.awssdk.services.s3.model.HeadObjectRequest
import software.amazon.awssdk.services.s3.model.NoSuchKeyException
import software.amazon.awssdk.services.s3.model.ObjectIdentifier
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import software.amazon.awssdk.services.s3.model.S3Exception
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest

class S3FileStorageClient(
    private val s3Client: S3Client,
    private val s3Presigner: S3Presigner,
    private val bucket: String
) : FileStorageClient {

    companion object {
        private const val NOT_FOUND_STATUS_CODE = 404
        private const val DELETE_BATCH_SIZE = 1_000
    }

    override fun createUploadUrl(
        objectKey: String,
        contentType: String,
        contentLength: Long,
        expiration: Duration
    ): String {
        val putObjectRequest = PutObjectRequest.builder()
            .bucket(bucket)
            .key(objectKey)
            .contentType(contentType)
            .contentLength(contentLength)
            .overrideConfiguration(
                AwsRequestOverrideConfiguration.builder()
                    .putHeader("If-None-Match", "*")
                    .build()
            )
            .build()
        val presignRequest = PutObjectPresignRequest.builder()
            .signatureDuration(expiration)
            .putObjectRequest(putObjectRequest)
            .build()
        return execute(message = "업로드 주소를 생성하지 못했습니다.") {
            s3Presigner.presignPutObject(presignRequest).url().toString()
        }
    }

    override fun createDownloadUrl(
        objectKey: String,
        expiration: Duration
    ): String {
        val getObjectRequest = GetObjectRequest.builder()
            .bucket(bucket)
            .key(objectKey)
            .build()
        val presignRequest = GetObjectPresignRequest.builder()
            .signatureDuration(expiration)
            .getObjectRequest(getObjectRequest)
            .build()
        return execute(message = "보기 주소를 생성하지 못했습니다.") {
            s3Presigner.presignGetObject(presignRequest).url().toString()
        }
    }

    override fun findObjectSize(objectKey: String): Long? {
        val headObjectRequest = HeadObjectRequest.builder()
            .bucket(bucket)
            .key(objectKey)
            .build()
        return execute(message = "파일 정보를 조회하지 못했습니다.") {
            findContentLength(headObjectRequest = headObjectRequest)
        }
    }

    /** quiet 응답에는 실패한 객체만 포함된다. */
    override fun deleteObjects(objectKeys: List<String>): Set<String> {
        val failedKeys = mutableSetOf<String>()
        objectKeys.chunked(size = DELETE_BATCH_SIZE).forEach { chunk ->
            val objectIdentifiers = chunk.map { ObjectIdentifier.builder().key(it).build() }
            val delete = Delete.builder()
                .objects(objectIdentifiers)
                .quiet(true)
                .build()
            val deleteObjectsRequest = DeleteObjectsRequest.builder()
                .bucket(bucket)
                .delete(delete)
                .build()
            val response = execute(message = "파일을 삭제하지 못했습니다.") {
                s3Client.deleteObjects(deleteObjectsRequest)
            }
            response.errors().forEach { error ->
                val key = error.key()
                if (key == null || key !in chunk) {
                    throw S3FileStorageException(message = "삭제 실패한 파일을 식별하지 못했습니다.", cause = null)
                }
                failedKeys.add(key)
            }
        }
        return failedKeys
    }

    private fun findContentLength(headObjectRequest: HeadObjectRequest): Long? {
        try {
            return s3Client.headObject(headObjectRequest).contentLength()
        } catch (exception: NoSuchKeyException) {
            return null
        } catch (exception: S3Exception) {
            if (exception.statusCode() == NOT_FOUND_STATUS_CODE) {
                return null
            }
            throw exception
        }
    }

    private fun <T> execute(
        message: String,
        action: () -> T
    ): T {
        try {
            return action()
        } catch (exception: SdkException) {
            throw S3FileStorageException(
                message = message,
                cause = exception
            )
        }
    }
}
