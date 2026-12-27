package com.thanksletter.app.test.inquiry.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_LIMIT_EXCEEDED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryPhotoUploadDto
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_REGISTER_LIMIT_EXCEEDED
import com.thanksletter.app.core.inquiry.exception.InquiryTypeException
import com.thanksletter.app.core.inquiry.facade.InquiryFacade
import com.thanksletter.app.core.inquiry.presentation.request.InquiryPhotoUploadRequest
import com.thanksletter.app.core.inquiry.presentation.request.InquiryPhotoUploadsRequest
import com.thanksletter.app.core.inquiry.presentation.request.InquiryRegisterRequest
import com.thanksletter.app.test.inquiry.documentationtest.snippet.InquiryCommandSnippet.createInquiryPhotoUploadHandler
import com.thanksletter.app.test.inquiry.documentationtest.snippet.InquiryCommandSnippet.createInquiryRegisterHandler
import com.thanksletter.domain.inquiry.InquiryType.BUG
import io.mockk.every
import java.time.Instant
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 문의 등록, 사진 업로드 주소 발급 문서화 테스트")
internal class InquiryCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val REGISTER_PATH = "/api/inquiries"
        private const val PHOTO_UPLOAD_PATH = "/api/inquiries/photos/upload-urls"
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private const val INQUIRY_SEQ = 10L
        private val REGISTER_REQUEST = InquiryRegisterRequest(
            type = BUG,
            title = "사진이 올라가지 않아요",
            content = "쪽지에 사진을 첨부하면 계속 실패한다고 나옵니다.",
            fileIds = listOf(FILE_ID)
        )
        private val PHOTO_UPLOADS_REQUEST = InquiryPhotoUploadsRequest(
            photos = listOf(
                InquiryPhotoUploadRequest(
                    contentType = "image/jpeg",
                    fileSize = 2_048_000L
                )
            )
        )
        private val PHOTO_UPLOADS = listOf(
            InquiryPhotoUploadDto(
                fileId = FILE_ID,
                objectKey = "inquiries/$FILE_ID.jpg",
                uploadUrl = "https://bucket.s3.ap-northeast-2.amazonaws.com/inquiries/$FILE_ID.jpg?X-Amz-Signature=signature",
                expiresAt = Instant.parse("2026-12-21T12:05:00Z")
            )
        )
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var inquiryFacade: InquiryFacade

    @Test
    @DisplayName(value = "문의 등록에 성공하면 201 응답을 받는다.")
    fun inquiryRegisterCreatedDocumentationTest() {
        every {
            inquiryFacade.registerInquiry(
                tlUser = any(),
                command = any()
            )
        } returns INQUIRY_SEQ

        mockMvc.perform(
            post(REGISTER_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REGISTER_REQUEST))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.data.inquirySeq").value(INQUIRY_SEQ))
            .andDo(createInquiryRegisterHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내가 발급받지 않은 사진을 첨부해 문의를 등록하면 404 응답을 받는다.")
    fun notIssuedPhotoInquiryRegisterNotFoundDocumentationTest() {
        every {
            inquiryFacade.registerInquiry(
                tlUser = any(),
                command = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_NOT_FOUND)

        mockMvc.perform(
            post(REGISTER_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REGISTER_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createInquiryRegisterHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "업로드가 완료되지 않은 사진을 첨부해 문의를 등록하면 409 응답을 받는다.")
    fun notUploadedPhotoInquiryRegisterConflictDocumentationTest() {
        every {
            inquiryFacade.registerInquiry(
                tlUser = any(),
                command = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_NOT_UPLOADED)

        mockMvc.perform(
            post(REGISTER_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REGISTER_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createInquiryRegisterHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 다른 곳에 첨부한 사진을 첨부해 문의를 등록하면 409 응답을 받는다.")
    fun usedPhotoInquiryRegisterConflictDocumentationTest() {
        every {
            inquiryFacade.registerInquiry(
                tlUser = any(),
                command = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_ALREADY_USED)

        mockMvc.perform(
            post(REGISTER_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REGISTER_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createInquiryRegisterHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "문의 등록 한도를 초과하면 429를 응답받는다.")
    fun inquiryRegisterLimitDocumentationTest() {
        every {
            inquiryFacade.registerInquiry(
                tlUser = any(),
                command = any()
            )
        } throws InquiryTypeException.from(codeAndMessage = INQUIRY_REGISTER_LIMIT_EXCEEDED)

        mockMvc.perform(
            post(REGISTER_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REGISTER_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createInquiryRegisterHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "문의 사진 업로드 주소 발급에 성공하면 201 응답을 받는다.")
    fun inquiryPhotoUploadCreatedDocumentationTest() {
        every {
            inquiryFacade.issueInquiryPhotoUploads(
                tlUser = any(),
                commands = any(),
                issuedAt = any()
            )
        } returns PHOTO_UPLOADS

        mockMvc.perform(
            post(PHOTO_UPLOAD_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PHOTO_UPLOADS_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createInquiryPhotoUploadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "사진 업로드 주소 발급 한도를 넘으면 429 응답을 받는다.")
    fun inquiryPhotoUploadLimitDocumentationTest() {
        every {
            inquiryFacade.issueInquiryPhotoUploads(
                tlUser = any(),
                commands = any(),
                issuedAt = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_LIMIT_EXCEEDED)

        mockMvc.perform(
            post(PHOTO_UPLOAD_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PHOTO_UPLOADS_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createInquiryPhotoUploadHandler(identifier = IDENTIFIER))
    }
}
