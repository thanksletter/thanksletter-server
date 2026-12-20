package com.thanksletter.app.test.inquiry.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.app.core.inquiry.application.dto.InquiryDetailDto
import com.thanksletter.app.core.inquiry.application.dto.InquiryDetailResultDto
import com.thanksletter.app.core.inquiry.application.dto.InquiryPhotoDto
import com.thanksletter.app.core.inquiry.application.dto.InquirySummaryDto
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_NOT_FOUND
import com.thanksletter.app.core.inquiry.exception.InquiryTypeException
import com.thanksletter.app.core.inquiry.facade.InquiryFacade
import com.thanksletter.app.test.inquiry.documentationtest.snippet.InquiryQuerySnippet.createInquiryDetailHandler
import com.thanksletter.app.test.inquiry.documentationtest.snippet.InquiryQuerySnippet.createInquirySummariesHandler
import com.thanksletter.domain.inquiry.InquiryType.BUG
import com.thanksletter.domain.inquiry.InquiryType.USAGE
import io.mockk.every
import java.time.LocalDateTime
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 내 문의 목록, 상세 조회 문서화 테스트")
internal class InquiryQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val SUMMARIES_PATH = "/api/inquiries"
        private const val DETAIL_PATH = "/api/inquiries/{inquirySeq}"
        private const val INQUIRY_SEQ = 10L
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private val INQUIRIES = listOf(
            InquirySummaryDto(
                inquirySeq = 12L,
                type = BUG,
                title = "사진이 올라가지 않아요",
                createdAt = LocalDateTime.of(2026, 12, 21, 3, 0),
                answeredAt = LocalDateTime.of(2026, 12, 21, 5, 30)
            ),
            InquirySummaryDto(
                inquirySeq = 11L,
                type = USAGE,
                title = "친구 추가는 어떻게 하나요",
                createdAt = LocalDateTime.of(2026, 12, 20, 9, 0),
                answeredAt = null
            )
        )
        private val DETAIL = InquiryDetailResultDto(
            inquiry = InquiryDetailDto(
                inquirySeq = INQUIRY_SEQ,
                type = BUG,
                title = "사진이 올라가지 않아요",
                content = "쪽지에 사진을 첨부하면 계속 실패한다고 나옵니다.",
                createdAt = LocalDateTime.of(2026, 12, 21, 3, 0),
                answerContent = "불편을 드려 죄송합니다. 문제를 수정했습니다.",
                answeredAt = LocalDateTime.of(2026, 12, 21, 5, 30)
            ),
            photos = listOf(
                InquiryPhotoDto(
                    fileId = FILE_ID,
                    url = "https://bucket.s3.ap-northeast-2.amazonaws.com/inquiries/$FILE_ID.jpg?X-Amz-Signature=signature"
                )
            )
        )
    }

    @Autowired
    private lateinit var inquiryQueryService: InquiryQueryUseCase

    @Autowired
    private lateinit var inquiryFacade: InquiryFacade

    @Test
    @DisplayName(value = "내 문의 목록 조회에 성공하면 200 응답을 받는다.")
    fun inquirySummariesOkDocumentationTest() {
        every {
            inquiryQueryService.findInquirySummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns INQUIRIES

        mockMvc.perform(
            get(SUMMARIES_PATH)
                .param("index", "13")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data[0].answered").value(true))
            .andExpect(jsonPath("$.data[1].answered").value(false))
            .andDo(createInquirySummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내 문의 상세 조회에 성공하면 200 응답을 받는다.")
    fun inquiryDetailOkDocumentationTest() {
        every {
            inquiryFacade.findInquiryDetail(
                tlUser = any(),
                inquirySeq = any()
            )
        } returns DETAIL

        mockMvc.perform(get(DETAIL_PATH, INQUIRY_SEQ))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.answer.content").value(DETAIL.inquiry.answerContent))
            .andDo(createInquiryDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내가 등록하지 않은 문의를 상세 조회하면 404 응답을 받는다.")
    fun notMyInquiryDetailNotFoundDocumentationTest() {
        every {
            inquiryFacade.findInquiryDetail(
                tlUser = any(),
                inquirySeq = any()
            )
        } throws InquiryTypeException.from(codeAndMessage = INQUIRY_NOT_FOUND)

        mockMvc.perform(get(DETAIL_PATH, INQUIRY_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createInquiryDetailHandler(identifier = IDENTIFIER))
    }
}
